import Lean
open Lean
/-- Prints the modules loaded when the given modules are imported the way the server does it
(public parts only). usage: lean --run Closure.lean Garden.Content Init.Grind -/
def main (args : List String) : IO Unit := do
  initSearchPath (← findSysroot)
  let env ← importModules (args.toArray.map fun a => { module := a.toName }) {} (loadExts := false) (level := .exported)
  for m in env.header.moduleNames do IO.println m
