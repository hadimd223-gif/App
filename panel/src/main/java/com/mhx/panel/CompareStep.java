package com.mhx.panel;

import android.content.Context;
import android.util.Log;
import java.io.File;
import org.json.JSONArray;
import org.json.JSONObject;

/** START "Compare": first time the server keeps only the files that differ from this phone's original; START swaps them in, next START puts the original back. */
final class CompareStep {
    private CompareStep() {}
    static final String REF = "compare";

    static JSONObject cfg(JSONObject sync) {
        JSONObject c = sync == null ? null : sync.optJSONObject("compare");
        return c != null && c.optBoolean("enabled") && c.optString("package").matches("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$") ? c : null;
    }

    /** blocking; null = ok, else the message to show */
    static String run(Context ctx, JSONObject c) {
        String pkg = c.optString("package"), path = c.optString("path");
        if (!path.matches("^[A-Za-z0-9._\\-/*=]+$") || path.contains("..")) return "অ্যাডমিনের পাথ ঠিক নয়";
        if (!AppPatch.isOwn(ctx, pkg)) return pkg + " ইনস্টল নেই, অথবা প্যানেলের একই কী দিয়ে সাইন করা নয়";
        String dir = null;
        if ("apk".equals(c.optString("base"))) {          // /data/app/~~random==/pkg-random==/  -> asked from the package manager
            String o = FastRoot.run("pm path " + pkg + " | head -1", 30000L).out.trim();
            if (o.startsWith("package:")) dir = new File(o.substring(8)).getParent();
        } else dir = SecureStore.appDataDir(pkg);
        if (dir == null) return pkg + " ইনস্টল করা নেই";
        String target = "";
        for (String l : FastRoot.run("for f in " + RootUtil.q(dir) + "/" + path + "; do [ -f \"$f\" ] && { echo \"F=$f\"; break; }; done", 30000L).out.split("\n"))
            if (l.startsWith("F=")) target = l.substring(2).trim();
        if (target.isEmpty()) return "ফাইল পাওয়া যায়নি: " + path;
        File tmp = new File(ctx.getNoBackupFilesDir(), "compare");
        tmp.mkdirs();
        File orig = new File(tmp, "orig.zip"), delta = new File(tmp, "delta.zip"), merged = new File(tmp, "merged.zip");
        try {
            RootUtil.forceStop(pkg);
            final int ver = c.optInt("version");
            final String key = "compare|" + target;
            String hit = SecureStore.putCached(ver, key, target);       // done once already -> just paste the saved result
            if (!"MISS".equals(hit)) return hit;
            String e = SecureStore.exportFile(target, orig);
            if (e != null) return e;
            JSONObject d = c.optJSONObject("delta");
            if (d == null) {                              // first time only: send names + CRCs (not the file) to the server
                JSONArray a = new JSONArray();
                for (ApkMerge.E x : ApkMerge.list(orig)) a.put(new JSONArray().put(x.name).put(x.crc).put(x.size).put(x.method));
                Object[] r = LegendNet.post("/api/panel/compare", new JSONObject().put("version", c.optInt("version")).put("entries", a), true);
                if ((Integer) r[0] != 200) return LegendNet.errorOf((String) r[1], "compare failed");
                d = new JSONObject((String) r[1]).getJSONObject("delta");
            }
            SecureStore.Item it = SecureStore.Item.from(d);
            String de = FileSync.ensure(ctx, it, null);    // stored once, later STARTs do not download
            if (de != null) return de;
            String xe = SecureStore.exportBlob(it, delta);
            if (xe != null) return xe;
            int n = ApkMerge.merge(orig, delta, merged);
            String pe = SecureStore.putFile(merged, target, REF);   // original is backed up first
            if (pe == null) SecureStore.cacheExtracted(merged, ver, key);
            if (pe == null) Log.i("MHXStore", "compare: " + n + " file(s) swapped into " + target);
            return pe;
        } catch (Exception ex) {
            Log.e("MHXStore", "compare failed", ex);
            return "Compare ব্যর্থ: " + ex.getMessage();
        } finally {
            File[] l = tmp.listFiles();
            if (l != null) for (File x : l) x.delete();
        }
    }
}
