package com.mhx.panel;

import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;
import java.io.File;
import net.lingala.zip4j.ZipFile;
import net.lingala.zip4j.model.FileHeader;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.CompressionMethod;
import org.json.JSONArray;
import org.json.JSONObject;

/** START step: edit one zip-format file of one of OUR OWN apps (com.mhx.*) as set in Admin Control. STOP restores it (SecureStore session). */
final class AppPatch {
    private AppPatch() {}
    private static final String PKG = "^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$";

    /** "our own app" = installed and signed with the same key as this panel, whatever its package name is */
    static boolean isOwn(Context ctx, String pkg) {
        if (pkg == null || !pkg.matches(PKG)) return false;
        try {
            ctx.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }
    static JSONObject cfg(JSONObject sync) {
        JSONObject a = sync == null ? null : sync.optJSONObject("apptool");
        return a != null && a.optBoolean("enabled") && a.optString("package").matches(PKG) ? a : null;
    }

    /** blocking; null = ok, else the message to show */
    static String run(Context ctx, JSONObject a) {
        String pkg = a.optString("package"), path = a.optString("path"), work = a.optString("work_dir", "/data/adb/mhxpanel/work");
        if (!isOwn(ctx, pkg)) return pkg + " ইনস্টল করা নেই";
        if (!path.matches("^[A-Za-z0-9._\\-/*=~+@]+$") || path.contains("..") || !work.matches("^/data/[A-Za-z0-9._\\-/=]+$") || work.contains("..")) return "অ্যাডমিনের পাথ ঠিক নয়";
        String dir;
        if ("apk".equals(a.optString("base"))) {           // /data/app/~~random==/pkg-random==/  -> asked from the package manager
            RootUtil.Res r = FastRoot.run("pm path " + pkg + " | head -1", 30000L);
            String o = r.out.trim();
            dir = o.startsWith("package:") ? new File(o.substring(8)).getParent() : null;
        } else dir = SecureStore.appDataDir(pkg);
        if (dir == null) return pkg + " ইনস্টল করা নেই";
        RootUtil.Res f = FastRoot.run("for f in " + RootUtil.q(dir) + "/" + path + "; do [ -f \"$f\" ] && { echo \"F=$f\"; break; }; done", 30000L);
        String target = "";
        for (String l : f.out.split("\n")) if (l.startsWith("F=")) target = l.substring(2).trim();
        if (target.isEmpty()) return "ফাইল পাওয়া যায়নি: " + path;
        File tmpDir = new File(ctx.getNoBackupFilesDir(), "apppatch");
        tmpDir.mkdirs();
        File zip = new File(tmpDir, "work.zip");
        try {
            RootUtil.forceStop(pkg);
            String e = SecureStore.exportFile(target, zip);
            if (e != null) return e;
            ZipFile zf = new ZipFile(zip);
            if (!zf.isValidZipFile()) return "এই ফাইলটা জিপ ফরম্যাটের নয়";
            JSONArray rules = a.optJSONArray("rules");
            for (int i = 0; rules != null && i < rules.length(); i++) {
                JSONObject rule = rules.getJSONObject(i);
                String entry = rule.getString("entry"), act = rule.optString("action");
                FileHeader old = zf.getFileHeader(entry);
                if ("delete".equals(act)) { if (old != null) zf.removeFile(entry); continue; }
                if ("replace".equals(act) && old == null) return "জিপের ভেতরে পাওয়া যায়নি: " + entry;
                SecureStore.Item it = SecureStore.Item.from(rule);
                String de = FileSync.ensure(ctx, it, null);
                if (de != null) return de;
                File nf = new File(tmpDir, "new_" + i);
                String xe = SecureStore.exportBlob(it, nf);
                if (xe != null) return xe;
                ZipParameters p = new ZipParameters();
                p.setFileNameInZip(entry);
                if (old != null && old.getCompressionMethod() == CompressionMethod.STORE) p.setCompressionMethod(CompressionMethod.STORE);
                if (old != null) zf.removeFile(entry);
                zf.addFile(nf, p);
                nf.delete();
            }
            String copy = work + "/" + new File(target).getName() + ".zip";
            FastRoot.run("mkdir -p " + RootUtil.q(work) + " && cat " + RootUtil.q(zip.getAbsolutePath()) + " > " + RootUtil.q(copy) + " && chmod 600 " + RootUtil.q(copy), 600000L);
            return SecureStore.putFile(zip, target, "apppatch");        // snapshot of the original first -> STOP puts it back
        } catch (Exception ex) {
            Log.e("MHXStore", "app patch failed", ex);
            return "অ্যাপ প্যাচ ব্যর্থ: " + ex.getMessage();
        } finally {
            File[] l = tmpDir.listFiles();
            if (l != null) for (File x : l) x.delete();
        }
    }
}
