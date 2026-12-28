# Using it

## All your hosts

The window opens on **All hosts**, with a card for each one. The list on the left shows the same hosts with their status,
and clicking one opens it on its own.

![All hosts, in the black look](images/all-hosts-black.png)

The figures across the top cover every host that's answering. The CPU ones are averages, and each host counts the same
however big it is. The disk ones are totals. You'll see them once you have two hosts or more.

## Reading the charts

The **CPU** chart is the whole machine, so 100% means every core is flat out:

| Colour | What it is |
|---|---|
| Green, **User** | Running programs, such as the database |
| Orange, **System** | Time in the operating system itself |
| Blue, **I/O wait** | Cores with nothing to do but wait for the disk. Linux only |
| Pink, **Stolen** | Time a virtual machine wanted but its hypervisor gave to somebody else. Linux only, and it only appears if there is some |

**Busy** is everything except I/O wait. A core that's waiting for a disk is still free to do something else, so a host with
a lot of blue is short of disk and not CPU.

The **Disk I/O** chart is reads and writes, in MB a second, for all the host's disks together. Each one has its own scale, so
check the numbers on the left before you compare two hosts.

## One host

Click a host in the list for a closer look.

![One host, with the pointer over the chart](images/one-host.png)

Move the pointer over any chart to see the figures at that moment. The charts hold the last 120 readings, which is four
minutes at the normal rate.

- **Memory** leaves out file cache, because the system gives that back when a program needs it.
- **Run queue** is how many threads are running or waiting for a CPU, and the dashed line is the number of cores. Over the
  line, threads are queuing. **Blocked** ones are stuck waiting for I/O.
- **Swapping** should be flat. If it isn't, the host is short of memory, and everything on it will be slow.

On a machine with far more cores than it needs, the line would be way off the top, so you'll see a label such as
*↑ 128 cores* instead.

Not every system reports everything. macOS and Solaris don't give I/O wait, and macOS doesn't count blocked threads. A dash
means there's no figure.

## The small window

Click **Small window** and the monitor shrinks into a corner of your screen, so you can leave it running while you get on
with something else. The button with the arrow brings the full window back.

![The small window](images/small-window.png)

It has room for about three hosts, and you can scroll to the rest. Make it narrower and the disk charts drop out, leaving
just the CPU:

![The small window, made narrower](images/small-window-narrow.png)

You can start it that way too. It goes to the bottom right unless you say otherwise:

```sh
./cpumonitor --small
./cpumonitor --small top-left
```

The other corners are `top-right` and `bottom-left`.

## Preferences

![Preferences](images/preferences.png)

- **Appearance** is white, black, or whatever your system uses. The button in the header switches between the two as well.
  This is the one setting that's remembered next time.
- **Refresh every** goes from 1 to 10 seconds.
- **Scale charts automatically** fits the disk, run queue and swapping charts to what's on them. Turn it off and a chart
  keeps the height of its biggest spike, which makes it easier to compare now with earlier.

## Recording

**Record** writes every reading to a CSV file, for all your hosts, until you click **Stop recording**. The bottom of the
window shows the file name and how long it's been going. The file is in the `bin` directory, with a name like
`cpu28Dec2026103000-1234567890.csv`.

There's a row for each host at each reading:

```csv
Name,Time,User %,System %,I/O wait %,Stolen %,Read MB/s,Write MB/s,Memory %,Swapped in MB/s,Swapped out MB/s,Swap used MB,Run queue,Blocked
RAC node 1,10:30:02,38.12,8.94,7.50,0.00,339.48,111.71,60.93,0.00,0.00,0.00,15.00,3.00
```

A figure the host doesn't give is left empty. If a host drops out there are no rows for it until it's back.

## When something's wrong

**No answer** means the monitor can't reach the host at the moment. It makes three tries, waiting five seconds between
them, and the list on the left shows which try is next. If the host comes back in that time, the chart carries on with a
gap where it was away.

**Stopped** means it's given up, and it won't bother the host again until you ask it to. Have a look at the message, sort
out the problem and click **Try again** for another three tries. You'll find the button on the host's card, on its own page
and in the small window, or you can right-click the host in the list.

If the address, username, password or key needs changing, use **Edit…** instead. It's next to the message, whether or not
the monitor is still trying, and it connects again when you save.

![A host that's stopped, with Try again and Edit beside the message](images/host-stopped.png)

A wrong password or key stops it on the first try. Trying a bad password over and over is a good way to get an account
locked. So does a [changed identity key](configuration.md#when-a-hosts-identity-key-changes).

**The chart is empty but it says Connecting.** The first reading needs a second one to compare with, so give it a few
seconds.

**You need more detail.** Start it with `-debug` and the full error is printed in the terminal.
