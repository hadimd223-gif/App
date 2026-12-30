package com.mhx.panel;

import java.io.File;
import java.io.FileOutputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Zip/APK merge: entries are copied raw (no re-compression), stored entries stay aligned (.so 16 KB, others 4 bytes). No zip64. */
final class ApkMerge {
    private ApkMerge() {}

    static final class E {
        String name; byte[] raw; int flags, method, time, attr; long crc, csize, size, lho;
    }

    static List<E> list(File f) throws IOException {
        RandomAccessFile in = new RandomAccessFile(f, "r");
        try {
            int n = (int) Math.min(in.length(), 65557);
            ByteBuffer t = read(in, in.length() - n, n);
            int p = n - 22;
            while (p >= 0 && t.getInt(p) != 0x06054b50) p--;
            if (p < 0) throw new IOException("not a zip/apk file");
            int count = t.getShort(p + 10) & 0xffff;
            long cdSize = t.getInt(p + 12) & 0xffffffffL, cdOff = t.getInt(p + 16) & 0xffffffffL;
            if (count == 0xffff || cdOff == 0xffffffffL) throw new IOException("zip64 is not supported");
            ByteBuffer c = read(in, cdOff, (int) cdSize);
            List<E> out = new ArrayList<E>();
            int q = 0;
            for (int i = 0; i < count; i++) {
                if (c.getInt(q) != 0x02014b50) throw new IOException("broken zip directory");
                E e = new E();
                e.flags = c.getShort(q + 8) & 0xffff; e.method = c.getShort(q + 10) & 0xffff; e.time = c.getInt(q + 12);
                e.crc = c.getInt(q + 16) & 0xffffffffL; e.csize = c.getInt(q + 20) & 0xffffffffL; e.size = c.getInt(q + 24) & 0xffffffffL;
                int nl = c.getShort(q + 28) & 0xffff, xl = c.getShort(q + 30) & 0xffff, cl = c.getShort(q + 32) & 0xffff;
                e.attr = c.getInt(q + 38); e.lho = c.getInt(q + 42) & 0xffffffffL;
                e.raw = new byte[nl];
                for (int k = 0; k < nl; k++) e.raw[k] = c.get(q + 46 + k);
                e.name = new String(e.raw, "UTF-8");
                out.add(e);
                q += 46 + nl + xl + cl;
            }
            return out;
        } finally { in.close(); }
    }

    /** out = base, with every entry of delta replacing (or added to) it. Returns the number of entries taken from delta. */
    static int merge(File base, File delta, File out) throws IOException {
        Map<String, E> fresh = new LinkedHashMap<String, E>();
        for (E e : list(delta)) fresh.put(e.name, e);
        int taken = fresh.size();
        RandomAccessFile a = new RandomAccessFile(base, "r"), b = new RandomAccessFile(delta, "r");
        OutputStream os = new BufferedOutputStream(new FileOutputStream(out), 1 << 16);
        try {
            List<E> done = new ArrayList<E>();
            List<Long> offs = new ArrayList<Long>();
            long pos = 0;
            byte[] buf = new byte[1 << 16];
            List<E> order = list(base);
            int baseCount = order.size();
            for (E e : order) { E r = fresh.remove(e.name); done.add(r != null ? r : e); offs.add(r != null ? 1L : 0L); }
            for (E e : fresh.values()) { done.add(e); offs.add(1L); }
            if (done.size() >= 0xffff || (baseCount == 0 && done.isEmpty())) throw new IOException("unsupported zip");
            for (int i = 0; i < done.size(); i++) {
                E e = done.get(i);
                RandomAccessFile src = offs.get(i) == 1L ? b : a;
                ByteBuffer h = read(src, e.lho, 30);
                long data = e.lho + 30 + (h.getShort(26) & 0xffff) + (h.getShort(28) & 0xffff);
                int pad = 0;
                if (e.method == 0) {
                    int al = e.name.endsWith(".so") ? 16384 : 4;
                    pad = (int) ((al - (pos + 30 + e.raw.length) % al) % al);
                }
                ByteBuffer l = le(30);
                l.putInt(0x04034b50).putShort((short) 20).putShort((short) (e.flags & ~8)).putShort((short) e.method).putInt(e.time)
                 .putInt((int) e.crc).putInt((int) e.csize).putInt((int) e.size).putShort((short) e.raw.length).putShort((short) pad);
                os.write(l.array()); os.write(e.raw); os.write(new byte[pad]);
                offs.set(i, pos);
                pos += 30 + e.raw.length + pad + e.csize;
                src.seek(data);
                for (long left = e.csize; left > 0; ) {
                    int r = src.read(buf, 0, (int) Math.min(buf.length, left));
                    if (r < 0) throw new IOException("truncated zip");
                    os.write(buf, 0, r); left -= r;
                }
            }
            long cdStart = pos;
            for (int i = 0; i < done.size(); i++) {
                E e = done.get(i);
                ByteBuffer c = le(46);
                c.putInt(0x02014b50).putShort((short) 20).putShort((short) 20).putShort((short) (e.flags & ~8)).putShort((short) e.method).putInt(e.time)
                 .putInt((int) e.crc).putInt((int) e.csize).putInt((int) e.size).putShort((short) e.raw.length).putShort((short) 0).putShort((short) 0)
                 .putShort((short) 0).putShort((short) 0).putInt(e.attr).putInt((int) offs.get(i).longValue());
                os.write(c.array()); os.write(e.raw);
                pos += 46 + e.raw.length;
            }
            if (pos > 0xfffffffeL) throw new IOException("file too large");
            ByteBuffer end = le(22);
            end.putInt(0x06054b50).putShort((short) 0).putShort((short) 0).putShort((short) done.size()).putShort((short) done.size())
               .putInt((int) (pos - cdStart)).putInt((int) cdStart).putShort((short) 0);
            os.write(end.array());
            return taken;
        } finally { os.close(); a.close(); b.close(); }
    }

    private static ByteBuffer le(int n) { return ByteBuffer.allocate(n).order(ByteOrder.LITTLE_ENDIAN); }

    private static ByteBuffer read(RandomAccessFile f, long at, int n) throws IOException {
        ByteBuffer b = le(n);
        f.seek(at); f.readFully(b.array());
        return b;
    }
}
