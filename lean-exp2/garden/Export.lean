import Garden.Catalog

/-!
`lake exe export-content [--root <dir>]… [--out <dir>]`

Checks every stage (see `Garden.Catalog`) and writes `<out>/worlds.json` and
`<out>/REPORT.md`. Exit status 1 when a stage breaks a rule; nothing is written then.
Without `--root` it loads the toolchain's `lib/lean` and `.lake/build/lib/lean`.
-/

open Lean Garden

private def parseArgs : List String → List String → String → Except String (List String × String)
  | [], roots, out => .ok (roots.reverse, out)
  | "--root" :: dir :: rest, roots, out => parseArgs rest (dir :: roots) out
  | "--out" :: dir :: rest, roots, _ => parseArgs rest roots dir
  | arg :: _, _, _ => .error s!"unknown argument {arg}"

private def report (r : Catalog.Result) : String := Id.run do
  let mut s := "# export-content report\n\n"
  s := s ++ s!"contentVersion `{r.contentVersion}`, Lean {Lean.versionString}\n\n"
  s := s ++ "| stage | name | par | moves in the model proof | cards the proof uses |\n| --- | --- | --- | --- | --- |\n"
  for c in r.checked do
    let cards := c.uses.toList.map toString |>.filter (c.hand.cards.contains ·) |>.map
      fun n => (Garden.Server.parseName n).getString!
    s := s ++ s!"| {c.stage.id} | {c.stage.name} | {c.stage.par} | {c.moves} | {", ".intercalate cards} |\n"
  s := s ++ "\nGame `rfl` guards (each must fail):\n\n"
  for (statement, tactics) in Catalog.rflGuards do
    s := s ++ s!"- `{statement}` is rejected by {", ".intercalate (tactics.map (s!"`{·}`"))}\n"
  return s

unsafe def main (args : List String) : IO UInt32 := do
  let (roots, out) ← match parseArgs args [] "export" with
    | .ok r => pure r
    | .error e => IO.eprintln e; return 2
  let roots : SearchPath ← if roots.isEmpty then
      pure [(← Lean.findSysroot) / "lib" / "lean", ".lake" / "build" / "lib" / "lean"]
    else pure (roots.map System.FilePath.mk)
  let cfg : Server.Config := {}
  let env ← Server.loadEnv roots cfg.ir
  let r ← Catalog.build env cfg Garden.worlds
  for c in r.checked do
    let mark := if c.problems.isEmpty then "ok " else "BAD"
    IO.println s!"{mark} {c.stage.id}  par {c.stage.par}  moves {c.moves}  {c.stage.name}"
  unless r.problems.isEmpty do
    IO.eprintln "\nproblems:"
    for p in r.problems do IO.eprintln s!"  {p}"
    return 1
  IO.FS.createDirAll out
  IO.FS.writeFile (System.FilePath.mk out / "worlds.json") r.json.compress
  IO.FS.writeFile (System.FilePath.mk out / "REPORT.md") (report r)
  IO.println s!"\n{r.checked.length} stages ok, contentVersion {r.contentVersion}"
  IO.println s!"wrote {out}/worlds.json and {out}/REPORT.md"
  return 0
