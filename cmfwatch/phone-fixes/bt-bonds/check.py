"""Run the patched ARM64 storage read and stock success/cleanup paths on the host."""
import sys
from pathlib import Path
from unicorn import Uc, UC_ARCH_ARM64, UC_MODE_ARM, UC_HOOK_CODE
from unicorn.arm64_const import UC_ARM64_REG_X0, UC_ARM64_REG_SP, UC_ARM64_REG_PC, UC_ARM64_REG_LR, UC_ARM64_REG_FP

image = Path(sys.argv[1]).read_bytes()
expected = bytes(range(32))


def check(case):
    cpu = Uc(UC_ARCH_ARM64, UC_MODE_ARM)
    cpu.mem_map(0, 0x1200000)
    cpu.mem_write(0, image)
    cpu.reg_write(UC_ARM64_REG_SP, 0x1100000)
    cpu.reg_write(UC_ARM64_REG_FP, 0x1100200)
    page = 0xf2e000
    for n in (20, 24):
        cpu.reg_write(UC_ARM64_REG_X0 + n, page)
    cpu.mem_write(page + 1173, b'\x01')
    cpu.mem_write(page + 1176, (1234).to_bytes(8, 'little'))
    calls = []

    def service(uc, pc, size, user_data):
        if pc == 0x7acd98:
            uc.emu_stop()
            return
        if 0x7ac320 <= pc < 0x7acd98:
            return
        x0, x1, x2 = (uc.reg_read(UC_ARM64_REG_X0 + n) for n in range(3))
        calls.append(pc)
        ret = 0
        if pc == 0xe5ff88:
            assert x0 == 32
            ret = 0 if case == 'allocation' else 0x1000000
        elif pc == 0xe606a8:
            assert uc.mem_read(x0, 28) == b'/data/misc/bt-bonds/storage\0'
            assert x1 == 0x80000
            ret = -1 if case == 'missing' else 42
        elif pc == 0xe60738:
            assert (x0, x1, x2) == (42, 0x1000000, 32)
            ret = 31 if case == 'short' else 32
            uc.mem_write(x1, expected[:ret])
        elif pc == 0xe60600:
            assert x0 == 42
        elif pc == 0xe5fe20:
            assert x0 == 0x1000000
        elif pc == 0xe60a50:
            assert x0 == 1234
        elif pc == 0xe5bfe4:
            assert int.from_bytes(uc.mem_read(x2 + 8, 8), 'little') == 0x2c9d9
        else:
            raise AssertionError(hex(pc))
        uc.reg_write(UC_ARM64_REG_X0, ret)
        uc.reg_write(UC_ARM64_REG_PC, uc.reg_read(UC_ARM64_REG_LR))

    cpu.hook_add(UC_HOOK_CODE, service)
    cpu.emu_start(0x7ac320, 0x11ffff0, count=150)
    assert cpu.reg_read(UC_ARM64_REG_PC) == 0x7acd98
    assert calls.count(0xe60600) == int(case in ('success', 'short'))
    assert calls.count(0xe5fe20) == int(case != 'allocation')
    assert calls.count(0xe60a50) == 1
    assert cpu.mem_read(page + 1172, 2) == bytes([case == 'success', 1])
    assert cpu.mem_read(page + 0x474, 32) == (expected if case == 'success' else bytes(32))
    print(case, 'OK')


for scenario in ('success', 'missing', 'short', 'allocation'):
    check(scenario)
