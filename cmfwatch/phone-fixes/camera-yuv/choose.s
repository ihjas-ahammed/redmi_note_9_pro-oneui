.text
ldr w11, [x8, #12]
cmp w11, #35
csel x11, x8, x9, eq
ldr w11, [x11, #4]
cmp w11, #1920
b.eq . - (0x107930 - 0x1077c0)
b . - (0x107934 - 0x10790c)
