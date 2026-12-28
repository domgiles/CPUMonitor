# Setting up your hosts

## The account

Any account that can log in over SSH will do. It doesn't need root or `sudo`. The monitor only reads what every user can
see: `/proc` on Linux, and commands such as `iostat` and `vmstat` on macOS and Solaris.

It keeps one SSH connection open to each host, with a small shell loop at the other end. When you close the monitor, the
loop ends.

## Adding a host

Click **Add host…** at the bottom of the list.

![Adding a host](images/add-host.png)

- **Host** is its name or IP address. Leave **Port** empty unless SSH isn't on 22.
- **Name** is what you'll see in the window and in recordings. Leave it empty to use the host name.
- **Username** is the account to log in as.
- **Log in with** is a password or an [SSH key](#ssh-keys).
- **Description** is optional, and appears beside the name.

**Test connection** logs in and reads the first figures. If it works, you'll see what the host is running, how many cores
it has and how much memory.

Click **Add host** and it starts monitoring straight away.

## Changing or removing one

Pick the host in the list, then use **Edit…** or **Remove…** at the top right. You can also right-click it in the list.
If a host won't connect, there's an **Edit…** next to the message on its card too, and in the small window.
When you're editing, leave the password empty to keep the one you had.

Removing a host takes it off the display and out of `cpu.xml`. It does nothing to the host itself.

## SSH keys

Choose **SSH key**. If you'd normally just type `ssh pi@myhost`, leave **Private key file** empty and it uses your standard
key: `id_ed25519`, `id_ecdsa` or `id_rsa` in `~/.ssh`. If you have more than one, it tries each of them.

To use a different key, pick its private key file. That's the one without `.pub` on the end.

![Logging in with an SSH key](images/ssh-key.png)

If the key has a passphrase, pick the file, even if it's a standard one, and type the passphrase in as well. The monitor
doesn't use `ssh-agent` or `~/.ssh/config`. The matching public key has to be in `~/.ssh/authorized_keys` on the host
already.

## Passwords

Passwords and passphrases in `cpu.xml` are scrambled so they can't be read over your shoulder. That wouldn't stop somebody
determined, so look after the file and keep it out of source control. An SSH key is the better choice where you can use
one.

If you'd rather not store the password, put it in an environment variable and type `env(NAME)` in the password box:

```sh
export RAC_PASSWORD='the-password'
./cpumonitor
```

On Windows that's `set RAC_PASSWORD=the-password`. In both cases the password to enter is `env(RAC_PASSWORD)`, and only
that text gets saved. Set the variable in the same terminal you start the monitor from.

## When a host's identity key changes

Every SSH server has its own identity key. The monitor remembers it the first time it connects, and stops if a different
one turns up later.

That's normal if the host has been rebuilt. Click **Edit…**, tick **Trust its new key** and save. If you weren't expecting
it, find out why first, because another machine could be answering in that host's place.

## Editing the file yourself

Everything above ends up in `bin/cpu.xml`, and you can write it by hand if you prefer. There's a `cpu.example.xml` next to
it to start from.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<CPUMonitor xmlns="http://www.dominicgiles.com/cpumonitor" Title="CPU Monitor">
    <MonitoredNode>
        <DisplayName>RAC node 1</DisplayName>
        <HostName>rac1.example.com</HostName>
        <Username>oracle</Username>
        <Password>env(RAC_PASSWORD)</Password>
        <Comment>Production cluster</Comment>
    </MonitoredNode>
    <MonitoredNode>
        <DisplayName>Application server</DisplayName>
        <HostName>app1.example.com</HostName>
        <Port>2222</Port>
        <Username>opc</Username>
        <PrivateKey>/home/me/.ssh/id_ed25519</PrivateKey>
    </MonitoredNode>
</CPUMonitor>
```

`HostName` and `Username` are required. Add a `Password`, or a `PrivateKey`, or neither to use your standard key. With both,
the password is the key's passphrase. A plain password is replaced with the scrambled version the first time the file is read.

To use a different file, or keep several for different groups of hosts:

```sh
./cpumonitor -c /path/to/test-hosts.xml
```

## Command-line options

| Option | What it does |
|---|---|
| `-c <file>` | Uses this configuration file instead of `cpu.xml` |
| `--small [corner]` | Starts as a [small window](using.md#the-small-window) in a corner of the screen |
| `-md` | The same as `--small`, from earlier versions |
| `-debug` | Prints full error details |
| `-h` | Lists the options |
