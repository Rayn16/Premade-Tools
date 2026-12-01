package tools.premade.vault;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Checks Hunt on a made-up phone. From the repo's top folder:
 *  javac -d /tmp/hunt android/app/src/main/java/tools/premade/vault/Hunt.java android/app/src/test/java/tools/premade/vault/HuntCheck.java && java -cp /tmp/hunt tools.premade.vault.HuntCheck */
public class HuntCheck {
    static File root;

    static File put(String rel, int size, long mtime) throws Exception {
        File f = new File(root, rel);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), new byte[size]);
        f.setLastModified(mtime * 1000);
        return f;
    }

    static void is(Object got, Object want, String what) {
        if (!String.valueOf(got).equals(String.valueOf(want))) throw new AssertionError(what + ": got " + got + ", want " + want);
    }

    public static void main(String[] a) throws Exception {
        root = Files.createTempDirectory("hunt").toFile();
        Set<String> listed = new HashSet<>(Arrays.asList("DCIM/Camera/still.jpg", "DCIM/Camera/twin.jpg"));
        put("DCIM/Camera/still.jpg", 5000, 100);
        put("DCIM/Camera/twin.jpg", 7000, 300); // Gallery shows it: never taken for a deleted file, though size and time fit
        File bin = put(".gallery/bin/2026/a8f3c1", 5000, 200); // a bin that renames what it takes: found by size and time
        put(".gallery/bin/2026/other", 5000, 999); // same size, another time and name: not it
        File named = put("Pictures/.hidden/trip_photo.jpg.bak", 6000, 999); // time lost, name kept
        put(".thumbs/small", 800, 400); // too small to tell apart
        put("Android/data/app/secret.jpg", 9000, 500); // a folder the walk must stay out of

        Hunt.Gone moved = new Hunt.Gone("DCIM/Camera/IMG_1.jpg", 5000, 200), byName = new Hunt.Gone("Pictures/trip_photo.jpg", 6000, 0),
                twin = new Hunt.Gone("DCIM/Camera/IMG_2.jpg", 7000, 300), tiny = new Hunt.Gone("DCIM/Camera/IMG_3.jpg", 800, 400),
                off = new Hunt.Gone("DCIM/Camera/IMG_4.jpg", 9000, 500), gone = new Hunt.Gone("DCIM/Camera/IMG_5.jpg", 4321, 600);
        List<Hunt.Gone> all = Arrays.asList(moved, byName, twin, tiny, off, gone);
        Hunt.find(root, all, listed, new HashSet<>(Arrays.asList("Android/data")));

        is(moved.at, bin, "renamed in a hidden bin");
        is(byName.at, named, "found by its name");
        is(twin.at, null, "a file Gallery still shows");
        is(tiny.at, null, "a tiny file");
        is(off.at, null, "a folder to stay out of");
        is(gone.at, null, "really gone");
        System.out.println("hunt ok");
    }
}
