#!/usr/bin/env python3
"""Align STORED (uncompressed) ZIP entries on 4-byte boundaries (zipalign equivalent)."""

import struct
import sys

LOCAL_MAGIC = 0x04034B50
CD_MAGIC = 0x02014B50
EOCD_MAGIC = 0x06054B50


def align_apk(src_path: str, dst_path: str, alignment: int = 4) -> None:
    data = open(src_path, "rb").read()

    # Locate End of Central Directory (search backwards)
    eocd_off = data.rfind(struct.pack("<I", EOCD_MAGIC))
    if eocd_off < 0:
        raise ValueError("EOCD not found")

    (
        _sig,
        _disk,
        _cd_disk,
        _disk_entries,
        total_entries,
        cd_size,
        cd_offset,
        comment_len,
    ) = struct.unpack_from("<IHHHHIIH", data, eocd_off)
    eocd_comment = data[eocd_off + 22 : eocd_off + 22 + comment_len]

    # Parse Central Directory entries
    entries = []
    pos = cd_offset
    for _ in range(total_entries):
        (
            sig,
            ver_made,
            ver_need,
            flags,
            method,
            mtime,
            mdate,
            crc,
            comp_size,
            uncomp_size,
            name_len,
            extra_len,
            cmt_len,
            disk_start,
            int_attr,
            ext_attr,
            local_off,
        ) = struct.unpack_from("<IHHHHHHIIIHHHHHII", data, pos)
        if sig != CD_MAGIC:
            raise ValueError("Bad CD entry")
        pos += 46
        name = data[pos : pos + name_len]
        pos += name_len
        cd_extra = data[pos : pos + extra_len]
        pos += extra_len
        cmt = data[pos : pos + cmt_len]
        pos += cmt_len
        entries.append(
            {
                "ver_made": ver_made,
                "ver_need": ver_need,
                "flags": flags,
                "method": method,
                "mtime": mtime,
                "mdate": mdate,
                "crc": crc,
                "comp_size": comp_size,
                "uncomp_size": uncomp_size,
                "name": name,
                "cd_extra": cd_extra,
                "cmt": cmt,
                "disk_start": disk_start,
                "int_attr": int_attr,
                "ext_attr": ext_attr,
                "local_off": local_off,
            }
        )

    out = bytearray()
    new_cd = bytearray()

    for ent in entries:
        l_off = ent["local_off"]
        (
            l_sig,
            l_ver,
            l_flags,
            l_method,
            l_mtime,
            l_mdate,
            l_crc,
            l_comp,
            l_uncomp,
            l_name_len,
            l_extra_len,
        ) = struct.unpack_from("<IHHHHHIIIHH", data, l_off)
        if l_sig != LOCAL_MAGIC:
            raise ValueError("Bad local header")

        hdr_end = l_off + 30 + l_name_len + l_extra_len
        l_name = data[l_off + 30 : l_off + 30 + l_name_len]
        l_extra = data[l_off + 30 + l_name_len : hdr_end]

        # Handle data descriptor (bit 3) if comp_size == 0 in local header
        payload_size = ent["comp_size"]
        payload = data[hdr_end : hdr_end + payload_size]

        # Strip existing zipalign padding if needed or compute padding
        new_local_off = len(out)
        # Clear bit 3 data descriptor if we emit full sizes, or preserve raw
        # Check alignment of payload start for STORED entries (method == 0) and non-empty
        if ent["method"] == 0 and payload_size > 0:
            base_header_len = 30 + len(l_name) + len(l_extra)
            rem = (new_local_off + base_header_len) % alignment
            pad = (alignment - rem) % alignment
            new_l_extra = l_extra + (b"\x00" * pad)
        else:
            new_l_extra = l_extra

        # Write local header
        out += struct.pack(
            "<IHHHHHIIIHH",
            LOCAL_MAGIC,
            l_ver,
            l_flags & ~0x08,  # sizes are known in local header
            l_method,
            l_mtime,
            l_mdate,
            ent["crc"],
            ent["comp_size"],
            ent["uncomp_size"],
            len(l_name),
            len(new_l_extra),
        )
        out += l_name
        out += new_l_extra
        out += payload

        # Write CD entry
        new_cd += struct.pack(
            "<IHHHHHHIIIHHHHHII",
            CD_MAGIC,
            ent["ver_made"],
            ent["ver_need"],
            ent["flags"] & ~0x08,
            ent["method"],
            ent["mtime"],
            ent["mdate"],
            ent["crc"],
            ent["comp_size"],
            ent["uncomp_size"],
            len(ent["name"]),
            len(ent["cd_extra"]),
            len(ent["cmt"]),
            ent["disk_start"],
            ent["int_attr"],
            ent["ext_attr"],
            new_local_off,
        )
        new_cd += ent["name"]
        new_cd += ent["cd_extra"]
        new_cd += ent["cmt"]

    new_cd_offset = len(out)
    out += new_cd
    out += struct.pack(
        "<IHHHHIIH",
        EOCD_MAGIC,
        0,
        0,
        len(entries),
        len(entries),
        len(new_cd),
        new_cd_offset,
        len(eocd_comment),
    )
    out += eocd_comment

    with open(dst_path, "wb") as f:
        f.write(out)


if __name__ == "__main__":
    if len(sys.argv) != 3:
        print(f"Usage: {sys.argv[0]} <input.apk> <output.apk>", file=sys.stderr)
        sys.exit(2)
    align_apk(sys.argv[1], sys.argv[2])
