package io.github.guluevruslan.bybb.ui.testing

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsConfiguration
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.text.AnnotatedString
import kotlin.test.assertTrue

internal fun <T> SemanticsConfiguration.valueOrNull(key: SemanticsPropertyKey<T>): T? =
    if (key in this) this[key] else null

internal fun ImageComposeScene.nodes(): List<SemanticsNode> {
    val result = mutableListOf<SemanticsNode>()
    fun visit(node: SemanticsNode) {
        result += node
        node.children.forEach(::visit)
    }
    semanticsOwners.forEach { visit(it.rootSemanticsNode) }
    return result
}

internal fun ImageComposeScene.unmergedNodes(): List<SemanticsNode> {
    val result = mutableListOf<SemanticsNode>()
    fun visit(node: SemanticsNode) {
        result += node
        node.children.forEach(::visit)
    }
    semanticsOwners.forEach { visit(it.unmergedRootSemanticsNode) }
    return result
}

internal fun SemanticsNode.text(): String =
    config.valueOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text } ?: ""

internal fun SemanticsNode.description(): String =
    config.valueOrNull(SemanticsProperties.ContentDescription)?.joinToString(" ") ?: ""

internal fun SemanticsNode.center(): Offset = boundsInRoot.center

internal fun SemanticsNode.role(): Role? =
    config.valueOrNull(SemanticsProperties.Role)

/** A node whose layout is empty is still in the tree, so the tests skip it. */
internal fun SemanticsNode.isShown(): Boolean =
    boundsInRoot.width > 0f && boundsInRoot.height > 0f

internal fun ImageComposeScene.nodeByText(text: String, prefix: Boolean = false): SemanticsNode =
    nodes().firstOrNull { node ->
        val value = node.text()
        (if (prefix) value.startsWith(text) else value == text) && node.isShown()
    } ?: error("Node '$text' was not found")

internal fun ImageComposeScene.nodeContaining(text: String): SemanticsNode =
    nodes().firstOrNull { node ->
        text in node.text() && node.isShown()
    } ?: error("Node containing '$text' was not found")

internal fun ImageComposeScene.nodeByDescription(description: String): SemanticsNode =
    nodes().firstOrNull { node ->
        node.description() == description && node.isShown()
    } ?: error("Node with description '$description' was not found")

internal fun ImageComposeScene.nodeByClickableTextPrefix(prefix: String): SemanticsNode =
    nodes().firstOrNull { node ->
        SemanticsActions.OnClick in node.config &&
            node.text().startsWith(prefix) &&
            node.isShown()
    } ?: error("Clickable node '$prefix' was not found")

internal fun ImageComposeScene.hasText(text: String): Boolean =
    nodes().any { node ->
        node.text() == text && node.isShown()
    }

internal fun ImageComposeScene.hasClickableText(text: String): Boolean =
    nodes().any { node ->
        node.text() == text &&
            SemanticsActions.OnClick in node.config &&
            node.isShown()
    }

internal fun ImageComposeScene.hasClickableTextPrefix(prefix: String): Boolean =
    nodes().any { node ->
        node.text().startsWith(prefix) &&
            SemanticsActions.OnClick in node.config &&
            node.isShown()
    }

internal fun ImageComposeScene.tab(label: String): SemanticsNode =
    nodes().firstOrNull { node ->
        node.text() == label &&
            SemanticsProperties.Selected in node.config &&
            SemanticsProperties.Role in node.config &&
            node.config[SemanticsProperties.Role] == Role.Tab &&
            node.isShown()
    } ?: error("Tab '$label' was not found")

internal fun ImageComposeScene.backRow(label: String): SemanticsNode =
    nodes().firstOrNull { node ->
        node.text() == label &&
            SemanticsProperties.Selected !in node.config &&
            SemanticsActions.OnClick in node.config &&
            node.isShown()
    } ?: error("Back row '$label' was not found")

internal fun ImageComposeScene.textFieldText(description: String): String {
    val node = nodeByDescription(description)
    return node.config.valueOrNull(SemanticsProperties.EditableText)?.text ?: ""
}

internal fun ImageComposeScene.setTextFieldText(description: String, text: String) {
    val node = nodeByDescription(description)
    val action = node.config[SemanticsActions.SetText]
    val result = action.action?.invoke(AnnotatedString(text))
    assertTrue(result == true, "Could not set the text field $description")
}
