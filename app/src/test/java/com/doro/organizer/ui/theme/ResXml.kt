package com.doro.organizer.ui.theme

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.w3c.dom.Element
import org.w3c.dom.Node

/** Reading the app's resource XML sources on the JVM (ThemeResourcesTest, DoroIconArtTest). */
internal object ResXml {
    const val ANDROID = "http://schemas.android.com/apk/res/android"

    fun parse(file: File): Element = DocumentBuilderFactory.newInstance()
        .apply { isNamespaceAware = true }
        .newDocumentBuilder()
        .parse(file)
        .documentElement

    /**
     * Every element in document order with its attributes (those [keep] accepts), sorted; comments and text ignored.
     * Two files with equal structures define the same resource.
     */
    fun structure(root: Element, keep: (Node) -> Boolean = { true }): List<String> = root.elements().map { element ->
        val attributes = (0 until element.attributes.length).map { element.attributes.item(it) }
            .filter(keep)
            .map { "${it.nodeName}=${it.nodeValue}" }
            .sorted()
        "${element.tagName} $attributes"
    }

    /** Every `<color>` of a values file, by name. */
    fun colors(file: File): Map<String, String> =
        parse(file).elements().filter { it.tagName == "color" }.associate { it.getAttribute("name") to it.textContent }
}

/** This element and every element below it, in document order. */
internal fun Element.elements(): List<Element> {
    val children = (0 until childNodes.length).map { childNodes.item(it) }
        .filter { it.nodeType == Node.ELEMENT_NODE }
        .map { it as Element }
    return listOf(this) + children.flatMap { it.elements() }
}

internal fun Element.android(name: String): String? = getAttributeNodeNS(ResXml.ANDROID, name)?.value
