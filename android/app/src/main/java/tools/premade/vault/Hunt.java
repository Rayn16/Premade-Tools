package tools.premade.vault;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds where a file went when it vanished from Gallery. Other brands' galleries (Infinix, Tecno, Xiaomi...) each
 * move deleted files into a hidden folder of their own, named differently on every phone. So this doesn't know any
 * names: it looks through everything Gallery doesn't show for the same file, which is one with the same size and the
 * same time or name. Plain Java, so HuntCheck can run it off the phone.
 */
final class Hunt {
    /** A file that vanished: where it was (under the phone's storage), its size, and when it last changed (seconds, 0 if unknown). */
    static final class Gone {
        final String rel;
        final long size, mtime;
        File at; // where it is now, once found

        Gone(String rel, long size, long mtime) { this.rel = rel; this.size = size; this.mtime = mtime; }

        boolean is(File f) {
            String name = rel.substring(rel.lastIndexOf('/') + 1), base = name.lastIndexOf('.') > 0 ? name.substring(0, name.lastIndexOf('.')) : name;
            return mtime > 0 && Math.abs(f.lastModified() / 1000 - mtime) <= 2 || base.length() >= 4 && f.getName().contains(base);
        }
    }

    /** Sets Gone.at on each one found. listed: what Gallery still shows; skip: folders not to enter. Both as paths under root. */
    static void find(File root, Collection<Gone> gone, Set<String> listed, Set<String> skip) {
        Map<Long, List<Gone>> bySize = new HashMap<>();
        for (Gone g : gone) if (g.size > 1024) bySize.computeIfAbsent(g.size, k -> new ArrayList<>()).add(g); // tiny files are too alike to tell apart
        if (!bySize.isEmpty()) walk(root, "", bySize, listed, skip, 0);
    }

    private static void walk(File dir, String rel, Map<Long, List<Gone>> bySize, Set<String> listed, Set<String> skip, int depth) {
        String[] names = dir.list();
        if (names == null) return;
        for (String n : names) {
            String r = rel.isEmpty() ? n : rel + "/" + n;
            if (listed.contains(r)) continue; // Gallery shows it, so it isn't in a bin. Most files stop here, unread.
            File f = new File(dir, n);
            if (f.isDirectory()) {
                if (depth < 12 && !skip.contains(r)) walk(f, r, bySize, listed, skip, depth + 1);
                continue;
            }
            List<Gone> same = bySize.get(f.length());
            if (same == null) continue;
            for (Gone g : same) if (g.at == null && g.is(f)) { g.at = f; break; }
        }
    }

    private Hunt() {}
}
