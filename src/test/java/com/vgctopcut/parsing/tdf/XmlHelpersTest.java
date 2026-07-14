package com.vgctopcut.parsing.tdf;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class XmlHelpersTest {

    private static Element parse(String xml) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        Document doc = dbf.newDocumentBuilder().parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
        return doc.getDocumentElement();
    }

    @Test
    void childrenReturnsOnlyDirectChildrenWithMatchingTag() throws Exception {
        Element root = parse("<root><item>a</item><other/><item>b</item></root>");
        List<Element> items = XmlHelpers.children(root, "item");
        assertEquals(2, items.size());
        assertEquals("a", items.get(0).getTextContent());
        assertEquals("b", items.get(1).getTextContent());
    }

    @Test
    void childrenOfNullParentReturnsEmptyList() {
        assertTrue(XmlHelpers.children(null, "item").isEmpty());
    }

    @Test
    void firstChildReturnsFirstMatchOrNull() throws Exception {
        Element root = parse("<root><item>a</item><item>b</item></root>");
        assertEquals("a", XmlHelpers.firstChild(root, "item").getTextContent());
        assertNull(XmlHelpers.firstChild(root, "missing"));
    }

    @Test
    void textReturnsTextContentOfFirstMatchOrNull() throws Exception {
        Element root = parse("<root><name>Gabriel</name></root>");
        assertEquals("Gabriel", XmlHelpers.text(root, "name"));
        assertNull(XmlHelpers.text(root, "missing"));
    }
}
