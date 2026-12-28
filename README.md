# CPU Monitor

A desktop application that watches the CPU, disk, memory, run queue and swapping of several hosts at once, over SSH. It's
part of the SwingBench family and shares its look with Database Time Monitor.

![Four hosts in one window](docs/guide/images/all-hosts.png)

[The guide](docs/guide/README.md) covers installing and using it. This page is for building it.

## Build from source

You need Java 17 and nothing else, as Ant is included:

```sh
./ant/bin/ant
```

That does a full deployment, and leaves a working copy in `cpumonitor/`, with its own README and the guide.

| Command | What it does |
|---|---|
| `./ant/bin/ant` | Clean, compile, build the JAR and deploy into `cpumonitor/` |
| `./ant/bin/ant run` | Compile and start it, with options in `-Drun.args='...'` |
| `./ant/bin/ant test` | Run the unit tests |
| `./ant/bin/ant screenshots` | Draw the pictures in `docs/guide/images` again |
| `./ant/bin/ant zip` | Deploy, then make a dated ZIP without your `cpu.xml` or recordings |

## Screenshots

The pictures are drawn by `GuideScreenshots` from the made-up hosts in `Demo`, both under `test/src`. They come out the same
every time, at twice their size on screen, and no window opens. Run `ant screenshots` after changing how anything looks,
and use the same files for the website.

## How it works

- `resources/scripts/collect.sh` is sent to each host and run by its `sh`. It prints facts about the machine, then raw
  counters every few seconds. Supporting another operating system means a new branch there and in `SampleReader`.
- `SshHost` logs in and streams the lines, `SampleReader` turns them into `Sample`s, and `HostPoller` does the retrying.
- `HostMonitor` holds the history for the display. Everything from there up belongs to the Swing event thread.
- `HostsFile` reads and changes `cpu.xml`, keeping comments and anything edited by hand.
- `Theme` and `Ui` came from Database Time Monitor. Keep the two in step.

SwingBench has its own older copy of `com.dom.cpumonitor`, which its coordinator uses. Changes here don't reach it.
