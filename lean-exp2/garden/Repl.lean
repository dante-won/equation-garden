import Garden.Catalog

/-!
`lake exe garden-repl [the options of garden-server]`

The game server for the PC: the same loop as `garden-server`, with the two things
the app would otherwise supply filled in. Without `--root` it loads the
toolchain's `lib/lean` and this package's build output, and its content version
is computed from the content itself, the way `export-content` does. One JSON
request per line on stdin, one response per line on stdout:

```
$ lake exe garden-repl
{"constants":4567,"event":"ready","lean":"4.33.0","us":51234}
{"id":1,"cmd":"openLevel","theorem":"MyNat.zero_add","cards":["MyNat.add_zero","MyNat.add_succ"],"tactics":["rfl","rw","induction"],"tidy":[]}
```
-/

open Lean Garden

unsafe def main (args : List String) : IO UInt32 :=
  Server.run args
    (defaultRoots := do
      -- `.lake/build/bin/garden-repl` → `.lake/build/lib/lean`
      let build := ((← IO.appPath).parent.bind (·.parent)).getD (".lake" / "build")
      return [(← Lean.findSysroot) / "lib" / "lean", build / "lib" / "lean"])
    (contentVersionOf := fun env cfg => do
      return some (← Catalog.build env cfg Garden.worlds).contentVersion)
