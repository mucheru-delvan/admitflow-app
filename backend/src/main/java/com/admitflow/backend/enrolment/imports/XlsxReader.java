package com.admitflow.backend.enrolment.imports;

import java.io.*;
import java.util.*;
import java.util.zip.*;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.*;

/** Reads the first sheet of an .xlsx using only the JDK. Each row is header -> text. */
public final class XlsxReader {
    public static List<Map<String, String>> read(InputStream in) throws Exception {
        Map<String, byte[]> parts = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(in)) {
            for (ZipEntry e; (e = zip.getNextEntry()) != null; ) parts.put(e.getName(), zip.readAllBytes());
        }
        if (!parts.containsKey("xl/worksheets/sheet1.xml")) throw new IOException("Not an .xlsx file");
        List<String> shared = new ArrayList<>();
        if (parts.containsKey("xl/sharedStrings.xml"))
            for (Element si : all(parse(parts.get("xl/sharedStrings.xml")).getDocumentElement(), "si"))
                shared.add(text(si, "t"));
        List<String[]> header = new ArrayList<>();
        Map<String, String> names = new LinkedHashMap<>();
        List<Map<String, String>> rows = new ArrayList<>();
        for (Element row : all(parse(parts.get("xl/worksheets/sheet1.xml")).getDocumentElement(), "row")) {
            Map<String, String> cells = new HashMap<>();
            for (Element c : all(row, "c")) {
                String col = c.getAttribute("r").replaceAll("\\d", "");
                String type = c.getAttribute("t");
                String v = type.equals("inlineStr") ? text(c, "t") : text(c, "v");
                if (type.equals("s") && !v.isEmpty()) v = shared.get(Integer.parseInt(v));
                cells.put(col, v.trim());
            }
            if (names.isEmpty()) { names.putAll(cells); continue; }
            Map<String, String> out = new HashMap<>();
            names.forEach((col, name) -> out.put(name, cells.getOrDefault(col, "")));
            rows.add(out);
        }
        return rows;
    }
    private static Document parse(byte[] xml) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return f.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
    }
    private static List<Element> all(Element parent, String tag) {
        NodeList n = parent.getElementsByTagName(tag);
        List<Element> list = new ArrayList<>(n.getLength());
        for (int i = 0; i < n.getLength(); i++) list.add((Element) n.item(i));
        return list;
    }
    private static String text(Element e, String tag) {
        StringBuilder s = new StringBuilder();
        for (Element x : all(e, tag)) s.append(x.getTextContent());
        return s.toString();
    }
}
