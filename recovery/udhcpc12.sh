#!/system/bin/sh
BB=/sbin/busybox
case "$1" in
  bound|renew)
    $BB ifconfig $interface $ip netmask ${subnet:-255.255.255.0} up
    for r in $router; do $BB route add default gw $r dev $interface; break; done
    echo "$ip" > /tmp/wifiadb/ip.txt ;;
esac
