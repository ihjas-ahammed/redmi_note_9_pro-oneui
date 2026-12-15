// curtana S911USQU8GZIF, com.android.bt 370399999, ARM64 only.
// Replace the slot-2 read loop inside get_secure_storage_key. The caller
// has already allocated 32 bytes in x21 and saved x25-x27 on the stack.
// Keep Samsung's success path (including the legacy bond migration).
.text
.global storage
storage:
    cbz x21, unavailable
    adr x0, path
    mov w1, #0x80000              // O_RDONLY | O_CLOEXEC
    bl open2_plt
    tbnz w0, #31, unavailable
    mov w22, w0
    mov x1, x21
    mov w2, #32
    bl read_plt
    mov x23, x0
    mov w0, w22
    bl close_plt
    cmp x23, #32
    b.ne unavailable
    // The original code uses x22 for its btif_storage.cc log record.
    adrp x22, source_page
    add x22, x22, #0x9d9
    b loaded
path:
    .asciz "/data/misc/bt-bonds/storage"
