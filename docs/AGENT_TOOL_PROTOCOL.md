# Agent Tool Protocol

Glitch projects use Model Context Protocol (MCP) as the shared interface between AI clients and applications.

## Roles

- **Glitch Agent Connect** is an MCP client. It can connect to an MCP endpoint, list its tools and call a selected tool after the user confirms the action.
- **Glitch Agent Connect** can also host a local MCP endpoint while its Activity is foregrounded. It exposes on-demand device diagnostics, Shizuku permission status and a proposal to open one of a small set of Android Settings screens.
- **Jelly Bridge** hosts a local MCP endpoint only after the user enables it. A visible Android special-use foreground service may keep the loopback endpoint alive while the user switches to Agent Connect. It exposes editor status and trim proposals; a proposal never starts an export.
- **Gemini-on-ds** provides a remote MCP bridge to its configured AI providers. Its MCP server is opt-in, token-protected and bound to loopback by default.

## Transport and authentication

Use MCP Streamable HTTP. Local Android endpoints bind to loopback only and require a per-session Bearer token. Example endpoints:

- Glitch Agent Connect: `http://127.0.0.1:8766/mcp`
- Jelly Bridge: `http://127.0.0.1:8765/mcp`
- Gemini-on-ds: `http://127.0.0.1:8081/mcp` (only after enabling MCP mode)

The endpoint and token are shown by the application while it is connected. Do not paste tokens into source control, logs, or public tickets. Remote endpoints must use HTTPS. A local endpoint is only reachable from the same Android device; a remote AI service cannot reach it unless a separately secured relay is configured.

## Tool contract

Every tool must declare a narrow purpose and JSON input schema. Use tool annotations honestly:

- read-only reports should be marked `readOnlyHint=true`;
- proposals should not be described as completed actions;
- destructive or persistent operations must be visibly identified and must require an approval flow in the user-facing app.

A safe flow is:

1. AI calls a read-only tool to inspect current project/device state.
2. AI calls a proposal tool with validated parameters.
3. The app displays a preview and the exact scope of the proposed change.
4. The user accepts or rejects it.
5. Only after acceptance does the app run the narrow, allowlisted operation.
6. The app returns a status and records a local audit entry.

Never expose a generic shell, arbitrary process execution, unrestricted file access, hidden background automation, credential extraction or silent settings writes as an MCP tool.

## Integrating another editor or app

MCP is a protocol, not a universal remote-control bypass. An application must expose an MCP server, public API, documented intent or an explicit plugin adapter. If a closed editor exposes no supported integration surface, no protocol can safely invent one. Prefer a plugin that translates a small set of editor-native operations into typed MCP tools.

## Jelly Bridge to Agent Connect handoff

1. Select a source video in Jelly Bridge.
2. Enable the MCP foreground service and copy its Bearer token.
3. In Agent Connect, connect to `http://127.0.0.1:8765/mcp` with that token.
4. Manually select `propose_trim`, review the JSON arguments and approve the tool call.
5. Return to Jelly Bridge and accept or reject the proposed range. Export remains a manual action and writes to a new destination file.

Glitch Agent Connect can send MCP tool definitions to an OpenAI Chat Completions-compatible provider, display one proposed tool call and require manual approval before execution; its result is then returned for one follow-up answer. Multi-step autonomous loops are not enabled. OpenAI Responses, OpenAI Chat Completions-compatible, Anthropic and Gemini can each propose one function call, subject to model support and explicit in-app approval. A closed third-party editor is not remotely controlled unless it exposes a supported API or intent; Jelly Bridge currently hands completed media to Android Sharesheet.

## Energy policy

- Start MCP listeners only after the user enables Connect mode.
- Bind local listeners to 127.0.0.1.
- Stop ordinary listeners and close client transports when the app leaves the foreground. A specifically documented foreground service may keep a user-enabled Jelly Bridge listener alive with a visible notification; it has no periodic work and is stopped explicitly by the user.
- Limit session count and idle lifetime.
- Do not poll for tools continuously; refresh only on connect or manual action.
- Keep media analysis/export separate from the MCP request thread and expose cancellation.


## OpenCode coding workspace adapter

Glitch Agent Connect can also connect to an OpenCode Server using HTTPS and Basic Auth. It uses the official API to check server info, create a session, submit a prompt and read recent assistant messages.

The adapter never calls the separate /shell or /command endpoints. The remote agent runs inside the server's own workspace and inherits the server's configured permissions, tools, model, and policies. The user should review the Codespace permissions and resulting diffs. A request is submitted only after an explicit Send action in the app.

An OpenCode server may execute its own configured coding workflow after accepting a prompt. This is distinct from the phone app executing arbitrary device commands. Keep the server private, protect it with Basic Auth, use HTTPS for remote access, and do not expose its port publicly without the supported access controls.
