# CPU Monitor

See how hard your servers are working, as it happens. Each host gets a CPU chart and a disk chart, with memory, the run
queue and swapping a click away. It works over SSH, so there's nothing to install on the hosts.

![Four hosts in one window](docs/guide/images/all-hosts.png)

## Start it

You need Java 17 or later. Run `java -version` to see what you have.

On macOS or Linux:

```sh
cd bin
./cpumonitor
```

If you get "permission denied", run `chmod +x cpumonitor` first.

On Windows:

```bat
cd bin
cpumonitor.bat
```

Click **Add host…**, fill in the details and use **Test connection** to check them. Any account that can log in over SSH
will do, with a password or a key. The hosts can run Linux, macOS or Solaris.

## Other ways to run it

| Command | What it does |
|---|---|
| `./cpumonitor --small` | Starts as a small window in the corner of the screen |
| `./cpumonitor -c <file>` | Uses a different configuration file |
| `./cpumonitor -h` | Lists all the options |

On Windows, use `cpumonitor.bat` with the same options.

## What's in here

| Where | What it is |
|---|---|
| `bin` | The start scripts. Your `cpu.xml` and any recordings end up here too |
| `bin/cpu.example.xml` | A starting point if you'd rather write the configuration file yourself |
| `lib/cpumonitor.jar` | The monitor and the libraries it needs |
| `docs/guide` | The guide |

Keep `bin` and `lib` together. Passwords in `cpu.xml` are only lightly scrambled, so look after that file and don't
include it if you pass a copy of this directory on.

## If a host stops

The monitor tries three times, five seconds apart, then shows the host as **Stopped**. Sort out the problem and click
**Try again**. If the username, password or key is wrong, use **Edit…** instead. For more detail, start the monitor with
`-debug`.

## More help

- [Installing it](docs/guide/installation.md), including moving from an earlier version
- [Setting up your hosts](docs/guide/configuration.md), including SSH keys and passwords
- [Using it](docs/guide/using.md), including how to read the charts and recording
