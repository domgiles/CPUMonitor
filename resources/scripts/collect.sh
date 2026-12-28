# Sent to each host over SSH and run by its sh. It only reads: nothing is installed or written.
# First come facts about the machine, then a block of counters every INTERVAL seconds, each ending "#end".
# A loop stops by itself once the connection has gone, as there is nowhere left to print to.
LC_ALL=C; export LC_ALL
PATH=$PATH:/usr/bin:/bin:/usr/sbin:/sbin; export PATH
n=INTERVAL
os=`uname -s`
echo "#fact system $os"
case "$os" in
Linux)
  name=`. /etc/os-release 2>/dev/null; echo "$PRETTY_NAME"`
  echo "#fact os ${name:-Linux `uname -r`}"
  echo "#fact cores `grep -c '^cpu[0-9]' /proc/stat`"
  echo "#fact cpu `sed -n 's/^model name[^:]*: *//p' /proc/cpuinfo | head -1`"
  echo "#fact page `getconf PAGESIZE 2>/dev/null || echo 4096`"
  while grep -hE '^([0-9.]+ [0-9.]+$|cpu |procs_|MemTotal:|MemFree:|MemAvailable:|Buffers:|Cached:|SwapTotal:|SwapFree:|pgpgin |pgpgout |pswpin |pswpout )' /proc/uptime /proc/stat /proc/meminfo /proc/vmstat
  do echo "#end"; sleep $n; done
  ;;
Darwin)
  echo "#fact os macOS `sw_vers -productVersion`"
  echo "#fact cores `sysctl -n hw.ncpu`"
  echo "#fact cpu `sysctl -n machdep.cpu.brand_string`"
  echo "#fact memory `sysctl -n hw.memsize`"
  echo "#fact page `sysctl -n hw.pagesize`"
  # iostat's first line covers the time since the machine started; the second takes n seconds, which paces the loop.
  while cpu=`iostat -C -n 0 -w $n -c 2 | tail -1` && echo "iostat $cpu"
  do
    vm_stat; sysctl vm.swapusage
    ioreg -rc IOBlockStorageDriver -w 0 | grep '"Statistics"'
    echo "running `ps -A -o state= | grep -c '^R'`"
    echo "#end"
  done
  ;;
SunOS)
  echo "#fact os Solaris `uname -r`"
  echo "#fact cores `psrinfo | wc -l`"
  echo "#fact cpu `psrinfo -pv 2>/dev/null | tail -1`"
  echo "#fact memorymb `prtconf 2>/dev/null | sed -n 's/^Memory size: *\([0-9]*\).*/\1/p'`"
  # As on macOS, the first line of figures is an average since boot and the second paces the loop.
  while vm=`vmstat -S $n 2` && echo "$vm" | sed 's/^/vmstat /'
  do
    kstat -p -c disk 2>/dev/null | egrep ':(nread|nwritten)[^a-z_]'
    swap -s
    echo "#end"
  done
  ;;
*)
  echo "#unsupported $os"
  ;;
esac
