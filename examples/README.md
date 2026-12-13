# Prebuilt examples — dev-signed, not official releases

These `.nx` files are built from `templates/` so you can try
installing a module before building one yourself:

| File | Source | Size | SHA-256 |
|---|---|---:|---|
| `hello-1.0.0.nx` | `templates/hello-module` | 24,435 B | `70cb88677e909070723333936756a1d2008ba39d78f6d543138a1c4c2f1b8d21` |
| `theme-example-1.0.0.nx` | `templates/theme-module` | 38,512 B | `bd104c2033aa1aade23cde54f17ca1aee646d3112de05aced0aed25f15acf7b4` |

**Signing:** each was signed with a throwaway **dev key** generated
for the example build. That private key is **not in this
repository** (and no private key ever belongs here — see
`.gitignore`). Consequences:

- NexPlayer will show the community / non-official author warning
  on install. That is expected for these examples.
- The author fingerprint is pinned on first install, and nobody
  can sign an "update" to these exact packages. That is fine:
  they are demos, not releases.
- Rebuilding a template yourself generates your own dev key in
  `.dev-key/` (git-ignored), so your build's fingerprint will
  differ from these examples. For anything you publish, generate
  a release key, back it up privately, and pass it explicitly:
  `plugin/pack.sh . --key /path/to/release-private.pem`.

Verify an example before installing it:

```sh
./nxpack validate examples/hello-1.0.0.nx
./nxpack inspect examples/hello-1.0.0.nx
```
