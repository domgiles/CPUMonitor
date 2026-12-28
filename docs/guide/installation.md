# Installing it

There's no installer. You unzip it and run it. Nothing gets installed on the hosts you monitor either.

## What you need

- **Java 17 or later** on the machine you're watching from. Run `java -version` to see what you have.
- **SSH access** to each host, with a password or a key. An ordinary account is enough.
- Hosts running **Linux**, **macOS** or **Solaris**.

## Start it

Unzip it wherever you keep your tools. Keep the `bin` and `lib` directories together, because the launcher looks for one
next to the other.

On macOS or Linux:

```sh
cd cpumonitor/bin
./cpumonitor
```

If you get "permission denied", your unzip tool dropped the executable flag. `chmod +x cpumonitor` puts it back.

On Windows:

```bat
cd cpumonitor\bin
cpumonitor.bat
```

The first time, there's nothing to monitor yet:

![The window before you've added a host](images/first-run.png)

Click **Add host…** and carry on with [Setting up your hosts](configuration.md).

## Where it keeps things

| File | What it's for |
|---|---|
| `bin/cpu.xml` | Your hosts. It's created when you add the first one |
| `bin/cpu….csv` | Recordings, if you make any |
| `~/.cpumonitor/preferences.properties` | Your choice of white or black |
| `~/.cpumonitor/known_hosts` | The identity key of each host, so it can tell if one changes |

## Moving to a newer version

Unzip the new version somewhere fresh and copy `bin/cpu.xml` across from the old one. Bring any recordings you want to
keep as well. Once you're happy, delete the old directory.

A `cpu.xml` from the CPU Monitor that came with SwingBench works too. Its passwords are saved again in the newer form the
first time it's read. Three things are different from that version:

- `-md` still works, and now opens the [small window](using.md#the-small-window).
- Recordings are CSV files with a row for each host, instead of one wide text file.
- Each host's identity key is checked. Before, any key was accepted.
