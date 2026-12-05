package app.riiced.patches.chesscom.hint

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.riiced.patches.chesscom.arcade.StandardAnimationsToStringFingerprint
import app.riiced.patches.chesscom.misc.settings.settingsPatch
import app.riiced.patches.chesscom.shared.Constants
import app.riiced.patches.chesscom.shared.boundReceiverType
import app.riiced.patches.chesscom.stockfish.stockfishPatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import org.w3c.dom.Document
import org.w3c.dom.Element
import com.android.tools.smali.dexlib2.iface.ClassDef

private const val HINT = "${Constants.EXTENSION_PACKAGE}/hint/Hint;"
private const val BOARD_STATE_PACKAGE = "Lcom/chess/chessboard/vm/movesinput/"
private const val V2_BOARD = "Lcom/chess/chessboard/v2/ChessBoardView;"
private const val V2_PIECES_LAMBDA = "Lcom/chess/chessboard/v2/PiecesView\$dynamicRipples\$2;"
private const val PIECE_VIEW = "Lcom/chess/chessboard/view/viewlayers/PieceView;"
private const val BUTTON_CLASS = "app.riiced.extension.chesscom.hint.HintButton"

private val CONTROL_BARS = mapOf(
    "live_game_control_view" to ("chatControlView" to "analyzeControlViewContainer"),
    "daily_game_control_view" to ("chatControlView" to "analyzeControlViewContainer"),
)

private fun Document.elementWithId(id: String): Element {
    val all = getElementsByTagName("*")
    for (i in 0 until all.length) {
        val element = all.item(i) as Element
        if (element.getAttribute("android:id").substringAfter('/') == id) return element
    }
    throw PatchException("$id was not found")
}

private val hintResourcePatch = resourcePatch(
    description = "Adds the separate lightbulb Hint button to live and daily game bars.",
) {
    execute {
        document("res/values/strings.xml").use { document ->
            val resources = document.documentElement
            val strings = resources.getElementsByTagName("string")
            if ((0 until strings.length).none { (strings.item(it) as Element).getAttribute("name") == "morphe_hint" }) {
                resources.appendChild(document.createElement("string").apply {
                    setAttribute("name", "morphe_hint")
                    textContent = "Hint"
                })
            }
        }
        get("res/values-tr/strings.xml").writeText(
            "<resources><string name=\"morphe_hint\">İpucu</string></resources>\n",
        )
        CONTROL_BARS.forEach { (layout, neighbours) ->
            document("res/layout/$layout.xml").use { document ->
                val before = document.elementWithId(neighbours.first)
                val after = document.elementWithId(neighbours.second)
                val hint = document.createElement(BUTTON_CLASS).apply {
                    setAttribute("android:id", "@+id/morpheHintControlView")
                    setAttribute("android:layout_width", "0dp")
                    setAttribute("android:layout_height", "wrap_content")
                    setAttribute("android:contentDescription", "@string/morphe_hint")
                    setAttribute("app:icon", "@drawable/glyph_device_bulb_fill")
                    setAttribute("app:text", "@string/morphe_hint")
                    setAttribute("app:layout_constraintTop_toTopOf", "parent")
                    setAttribute("app:layout_constraintBottom_toBottomOf", "parent")
                    setAttribute("app:layout_constraintStart_toEndOf", "@+id/${neighbours.first}")
                    setAttribute("app:layout_constraintEnd_toStartOf", "@+id/${neighbours.second}")
                    setAttribute("app:layout_constraintWidth_max", "@dimen/bottom_button_max_width")
                }
                before.setAttribute("app:layout_constraintEnd_toStartOf", "@+id/morpheHintControlView")
                after.setAttribute("app:layout_constraintStart_toEndOf", "@+id/morpheHintControlView")
                after.parentNode.insertBefore(hint, after)
            }
        }
    }
}

@Suppress("unused")
val hintPatch = bytecodePatch(
    name = "Hint in live games",
    description = "A separate configurable Stockfish Hint button for live and daily games. The first press " +
        "shows source squares and the second press shows matching blue arrows.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    // The original patch supplies the official Stockfish binary and its settings activity dependency.
    dependsOn(settingsPatch, stockfishPatch, hintResourcePatch)

    execute {
        val positionType = mutableClassDefBy(V2_BOARD).methods
            .single { it.name == "getPosition" && it.parameterTypes.isEmpty() }.returnType
        fun ClassDef.setsPosition() = methods.any { method ->
            method.name != "<init>" && method.returnType == "V" &&
                method.parameterTypes.map { it.toString() } == listOf(positionType) && method.implementation != null
        }
        val states = mutableListOf<ClassDef>()
        classDefForEach { classDef ->
            if (classDef.type.startsWith(BOARD_STATE_PACKAGE) && classDef.setsPosition() &&
                classDef.methods.any { it.name == "getPosition" && it.returnType == positionType && it.implementation != null }
            ) states += classDef
        }
        val state = mutableClassDefBy(states.singleOrNull() ?: throw PatchException("Expected one board view state, found ${states.size}"))
        state.methods.single {
            it.name != "<init>" && it.returnType == "V" &&
                it.parameterTypes.map { type -> type.toString() } == listOf(positionType)
        }.addInstructions(0, "invoke-static/range { p1 .. p1 }, $HINT->onPosition(Ljava/lang/Object;)V")
        mutableClassDefBy(V2_BOARD).methods.single {
            it.name == "setPosition" && it.parameterTypes.map { type -> type.toString() } == listOf(positionType)
        }.addInstructions(0, "invoke-static/range { p1 .. p1 }, $HINT->onPosition(Ljava/lang/Object;)V")

        val v2Pieces = classDefBy(V2_PIECES_LAMBDA).boundReceiverType()
        val v2Constructor = mutableClassDefBy(V2_BOARD).methods.filter { it.name == "<init>" }.single { constructor ->
            constructor.implementation?.instructions?.any { instruction ->
                ((instruction as? ReferenceInstruction)?.reference as? MethodReference)?.let { reference ->
                    reference.name == "<init>" && reference.definingClass == v2Pieces
                } == true
            } == true
        }
        v2Constructor.implementation!!.instructions.withIndex().filter { it.value.opcode == Opcode.RETURN_VOID }
            .map { it.index }.reversed().forEach { index ->
                v2Constructor.addInstructions(index, "invoke-static/range { p0 .. p0 }, $HINT->attach(Landroid/view/ViewGroup;)V")
            }

        val standardAnimations = StandardAnimationsToStringFingerprint.originalClassDef.type
        mutableClassDefBy(PIECE_VIEW).methods.single {
            it.returnType == "V" && it.parameterTypes.size == 2 &&
                it.parameterTypes.first().toString() == standardAnimations
        }.let { method ->
            method.implementation!!.instructions.withIndex().filter { it.value.opcode == Opcode.RETURN_VOID }
                .map { it.index }.reversed().forEach { index ->
                    method.addInstructions(index, "invoke-static/range { p0 .. p0 }, $HINT->attach(Landroid/view/ViewGroup;)V")
                }
        }
    }
}
