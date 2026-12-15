package com.joshsoftware.templateDrivenDocumentService.engine.config.builder.util;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

// Path helpers for template and bank paths: segments joined by '.', inner segments may end in []
public final class PathLists {

    public static final String LIST = "[]";
    // The last segment is never a list
    private static final Pattern FIELD_PATH = Pattern.compile("([^.\\[\\]\\s]+(\\[])?\\.)*[^.\\[\\]\\s]+");

    private PathLists() {
    }

    public static boolean isFieldPath(String path) {
        return path != null && FIELD_PATH.matcher(path).matches();
    }

    // "a[].b" -> "a", "a.b" -> "a", "a" -> "a"
    public static String firstSegment(String path) {
        int end = path.length();
        int dot = path.indexOf('.');
        int list = path.indexOf('[');
        if (dot >= 0) {
            end = dot;
        }
        if (list >= 0 && list < end) {
            end = list;
        }
        return path.substring(0, end);
    }

    // "A.B[].C" -> "A.B"; the path must hold a list
    public static String beforeFirstList(String path) {
        return path.substring(0, path.indexOf(LIST));
    }

    public static int lists(String path) {
        return (path.length() - path.replace(LIST, "").length()) / LIST.length();
    }

    // Object segments that hold the field: up to its first list (exclusive), minus the last segment
    public static List<String> parentSegments(String path) {
        String head = path.contains(LIST) ? beforeFirstList(path) : path;
        List<String> segments = Arrays.asList(head.split("\\."));
        return segments.subList(0, segments.size() - 1);
    }

    // Longest run of segments every path starts with
    public static List<String> commonPrefix(List<List<String>> paths) {
        List<String> common = paths.getFirst();
        for (List<String> path : paths) {
            int i = 0;
            while (i < common.size() && i < path.size() && common.get(i).equals(path.get(i))) {
                i++;
            }
            common = common.subList(0, i);
        }
        return common;
    }

    // Bank lists a template path needs: one per [] and one per filtered object (a pick-one) on the way
    public static int expectedLists(String template, String prefix, Set<String> filterPaths) {
        String[] segments = template.split("\\.");
        StringBuilder path = new StringBuilder(prefix);
        int count = 0;
        for (int i = 0; i < segments.length; i++) {
            path.append(segments[i]);
            boolean pickOne = i < segments.length - 1 && filterPaths.contains(path.toString());
            if (segments[i].endsWith(LIST) || pickOne) {
                count++;
            }
            path.append('.');
        }
        return count;
    }
}
