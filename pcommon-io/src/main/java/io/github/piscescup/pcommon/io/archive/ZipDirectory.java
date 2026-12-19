package io.github.piscescup.pcommon.io.archive;

import io.github.piscescup.pcommon.io.exception.SizeLimitExceededException;

import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;

import static java.nio.ByteOrder.LITTLE_ENDIAN;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.zip.ZipEntry.*;

/**
 * Reads the ZIP central directory before opening any output. This makes
 * entry counts, external Unix file types and compression sizes available
 * even when a local header defers its sizes to a data descriptor.
 *
 * <p>All offsets are relative to one open channel. The caller also compares
 * the local names, methods, sizes and checksums with this inventory while
 * streaming the actual payload through {@link java.util.zip.ZipInputStream}.
 *
 * @implNote Metadata is read one record at a time. The end record and its
 * comment occupy at most 65,557 bytes. Single-disk ZIP64 records are supported.
 * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
 * Name: <b>Yuantong Ren</b>
 * @version 1.0.0
 * @since 1.0.0
 */
final class ZipDirectory {
    private static final int ZIP64_LOCATOR = 0x07064b50;
    private static final int ZIP64_END = 0x06064b50;
    private static final long UINT_MAX = 0xffff_ffffL;
    private static final int UNIX_TYPE = 0170000;
    private static final int DIRECTORY = 0040000;
    private static final int REGULAR = 0100000;

    private ZipDirectory() {
    }

    /**
     * Metadata required to check one local entry before and after streaming.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    record Entry(String name, int method, long size, long compressed, long crc, long offset) {
        boolean directory() {
            return name.endsWith("/");
        }

        void checkHeader(ZipEntry local) throws ZipException {
            if (local == null || !name.equals(local.getName()) || method != local.getMethod()) {
                throw new ZipException("ZIP local header differs from directory");
            }
        }

        void checkPayload(ZipEntry local) throws ZipException {
            if (size != local.getSize() || compressed != local.getCompressedSize() || crc != local.getCrc()
                || (size == 0 && crc != 0)) {
                throw new ZipException("ZIP entry size or checksum differs from directory");
            }
        }
    }

    /**
     * Archive bounds from the ordinary or ZIP64 central directory footer.
     *
     * @author Github: <a href="https://github.com/Piscescup">Pisces Cup</a><br>
     * Name: <b>Yuantong Ren</b>
     * @version 1.0.0
     * @since 1.0.0
     */
    private record End(long count, long start, long size, long position) {
    }

    /**
     * Returns regular files and directories ordered by local header offset.
     *
     * @param channel  the archive channel
     * @param maximum  the inclusive entry limit
     * @param transfer the cancellation source
     * @return a validated inventory
     * @throws IOException if the archive is invalid, unsupported or over the limit
     */
    static List<Entry> read(SeekableByteChannel channel, int maximum, ZipTransfer transfer) throws IOException {
        End end = findEnd(channel);
        if (end.count > maximum) throw SizeLimitExceededException.forEntryCount(maximum);
        if (end.size != end.position - end.start || end.count > end.size / CENHDR) {
            throw new ZipException("Invalid ZIP directory bounds");
        }
        var entries = new ArrayList<Entry>();
        channel.position(end.start);
        for (int i = 0; i < end.count; i++) {
            transfer.check();
            var header = read(channel, CENHDR);
            if (header.getInt(0) != CENSIG || u16(header, CENDSK) != 0 || (u16(header, CENFLG) & 1) != 0) {
                throw new ZipException("Invalid, split or encrypted ZIP entry");
            }
            int nameLength = u16(header, CENNAM);
            if (nameLength > ZipPaths.MAX_NAME_BYTES) throw new ZipException("ZIP entry name too long");
            String name = UTF_8.newDecoder().decode(read(channel, nameLength)).toString();
            int type = u16(header, CENATX + 2) & UNIX_TYPE;
            boolean reparsePoint = (u16(header, CENATX) & 0x400) != 0;
            if (reparsePoint || (type != 0 && type != (name.endsWith("/") ? DIRECTORY : REGULAR))) {
                throw new ZipException("Symbolic links and special ZIP entries are forbidden");
            }
            var extra = read(channel, u16(header, CENEXT));
            var entry = entry(header, name, extra);
            if (entry.offset > end.start - LOCHDR || entry.compressed > end.start - entry.offset - LOCHDR) {
                throw new ZipException("ZIP payload outside archive");
            }
            entries.add(entry);
            channel.position(channel.position() + u16(header, CENCOM));
        }
        if (channel.position() != end.position) throw new ZipException("Invalid ZIP directory length");
        entries.sort(Comparator.comparingLong(Entry::offset));
        long next = 0;
        for (var entry : entries) {
            if (entry.offset < next) throw new ZipException("Overlapping ZIP entries");
            next = entry.offset + LOCHDR + entry.compressed;
        }
        return entries;
    }

    private static Entry entry(ByteBuffer header, String name, ByteBuffer extra) throws ZipException {
        long size = u32(header, CENLEN);
        long packed = u32(header, CENSIZ);
        long offset = u32(header, CENOFF);
        ByteBuffer large = null;
        while (extra.hasRemaining()) {
            if (extra.remaining() < 4) throw new ZipException("Truncated ZIP extra field");
            int tag = Short.toUnsignedInt(extra.getShort());
            int length = Short.toUnsignedInt(extra.getShort());
            if (length > extra.remaining()) throw new ZipException("Invalid ZIP extra field length");
            if (tag == 1) {
                if (large != null) throw new ZipException("Duplicate ZIP64 metadata");
                large = extra.slice(extra.position(), length).order(LITTLE_ENDIAN);
            }
            // The ASi Unix field can carry a link target independently of file data.
            if (tag == 0x756e) throw new ZipException("Unsupported Unix link metadata");
            extra.position(extra.position() + length);
        }
        if (size == UINT_MAX) size = largeValue(large);
        if (packed == UINT_MAX) packed = largeValue(large);
        if (offset == UINT_MAX) offset = largeValue(large);
        int method = u16(header, CENHOW);
        if (method != STORED && method != DEFLATED) throw new ZipException("Unsupported ZIP method");
        if (name.endsWith("/") && size != 0) throw new ZipException("Nonempty ZIP directory entry");
        return new Entry(name, method, size, packed, u32(header, CENCRC), offset);
    }

    private static long largeValue(ByteBuffer field) throws ZipException {
        if (field == null || field.remaining() < 8) throw new ZipException("Missing ZIP64 value");
        long value = field.getLong();
        if (value < 0) throw new ZipException("Oversized ZIP64 value");
        return value;
    }

    private static End findEnd(SeekableByteChannel channel) throws IOException {
        long size = channel.size();
        int length = (int) Math.min(size, ENDHDR + 0xffff);
        long start = size - length;
        ByteBuffer tail = read(channel.position(start), length);
        for (int i = length - ENDHDR; i >= 0; i--) {
            if (tail.getInt(i) != ENDSIG || i + ENDHDR + u16(tail, i + ENDCOM) != length) continue;
            long position = start + i;
            if (tail.getInt(i + 4) != 0 || u16(tail, i + ENDSUB) != u16(tail, i + ENDTOT)) {
                throw new ZipException("Split ZIP archives are unsupported");
            }
            if (position >= 20) {
                ByteBuffer locator = read(channel.position(position - 20), 20);
                if (locator.getInt(0) == ZIP64_LOCATOR) return zip64End(channel, locator, position - 20);
            }
            return new End(u16(tail, i + ENDTOT), u32(tail, i + ENDOFF), u32(tail, i + ENDSIZ), position);
        }
        throw new ZipException("Missing ZIP end record");
    }

    private static End zip64End(SeekableByteChannel channel, ByteBuffer locator, long locatorStart) throws IOException {
        long position = locator.getLong(8);
        if (locator.getInt(4) != 0 || locator.getInt(16) != 1 || position < 0 || position > locatorStart - 56) {
            throw new ZipException("Invalid ZIP64 locator");
        }
        var record = read(channel.position(position), 56);
        if (record.getInt(0) != ZIP64_END || record.getLong(4) != locatorStart - position - 12
            || record.getLong(16) != 0 || record.getLong(24) != record.getLong(32)) {
            throw new ZipException("Invalid ZIP64 end record");
        }
        record.position(32);
        long count = largeValue(record);
        long size = largeValue(record);
        long offset = largeValue(record);
        return new End(count, offset, size, position);
    }

    private static ByteBuffer read(SeekableByteChannel channel, int length) throws IOException {
        var bytes = ByteBuffer.allocate(length).order(LITTLE_ENDIAN);
        while (bytes.hasRemaining()) {
            if (channel.read(bytes) < 0) throw new EOFException("Truncated ZIP metadata");
        }
        return bytes.flip();
    }

    private static int u16(ByteBuffer bytes, int offset) {
        return Short.toUnsignedInt(bytes.getShort(offset));
    }

    private static long u32(ByteBuffer bytes, int offset) {
        return Integer.toUnsignedLong(bytes.getInt(offset));
    }
}
