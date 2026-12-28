import Garden.Server

/-!
`garden-embedded --pipes <dir> [the options of garden-server]`

The game server for a host that cannot start a child process (iOS): the host links this program
into itself and calls its `main` on a thread of its own. The server then must not use the
process's stdin and stdout, and it cannot be restarted by killing it. So:

* It talks over named pipes that the host made: connection `n` (0, 1, 2, …) reads requests from
  `<dir>/in.<n>` and writes answers to `<dir>/out.<n>`.
* When the host closes its end of `in.<n>`, that connection ends and the next one begins with a
  fresh server: the environment is loaded again and state ids start at 0, exactly as after
  starting a new process. This is the host's "restart".

The host makes the pipes of connection `n + 1` before it opens those of connection `n`, so the
next pair is always there when this program gets to it. Each side opens `in` first, then `out`.
The lines on the pipes are the ones of `PROTOCOL.md`, starting with the ready event.
-/

open Garden

unsafe def main (args : List String) : IO UInt32 := do
  match args with
  | "--pipes" :: dir :: rest =>
    let mut n := 0
    repeat
      let input ← IO.FS.Handle.mk (System.FilePath.mk dir / s!"in.{n}") .read
      let output ← IO.FS.Handle.mk (System.FilePath.mk dir / s!"out.{n}") .write
      let _ ← Server.runOn (IO.FS.Stream.ofHandle input) (IO.FS.Stream.ofHandle output) rest
      n := n + 1
    return 0
  | _ =>
    IO.eprintln "usage: garden-embedded --pipes <dir> [the options of garden-server]"
    return 2
