// PreToolUse-Hook: verhindert, dass Claude jemals pusht oder Git-Hooks umgeht.
// Liest den Tool-Aufruf (JSON) von stdin und lehnt passende Shell-Befehle ab.
let input = "";
process.stdin.on("data", (chunk) => (input += chunk));
process.stdin.on("end", () => {
  let command = "";
  try {
    command = String(JSON.parse(input).tool_input?.command ?? "");
  } catch {
    return; // kein gültiges JSON -> nichts entscheiden
  }

  const rules = [
    {
      // git push, git -C dir push, git -c k=v push, git --no-pager push, ...
      pattern: /\bgit(?:\.exe)?(?:\s+(?:-C\s+\S+|-c\s+\S+|-\S+))*\s+push\b/i,
      reason: "git push ist in diesem Projekt für Claude verboten. Pushen macht nur der Nutzer selbst.",
    },
    {
      pattern: /\bgh(?:\.exe)?\b[^\n]*--push\b/i,
      reason: "Pushen (gh ... --push) ist in diesem Projekt für Claude verboten.",
    },
    {
      pattern: /\bgit(?:\.exe)?\b[^\n]*\s--no-verify\b/i,
      reason: "Git-Hooks dürfen nicht mit --no-verify umgangen werden.",
    },
  ];

  const hit = rules.find((r) => r.pattern.test(command));
  if (hit) {
    process.stdout.write(
      JSON.stringify({
        hookSpecificOutput: {
          hookEventName: "PreToolUse",
          permissionDecision: "deny",
          permissionDecisionReason: hit.reason,
        },
      })
    );
  }
});
