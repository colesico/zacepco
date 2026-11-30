# Project Setup & Development

## Prerequisites (Install pnpm)

### Windows
Run in PowerShell (as Administrator):

```powershell
corepack enable pnpm
```

Or via standalone PowerShell script:

```powershell
Invoke-WebRequest https://get.pnpm.io/install.ps1 -UseBasicParsing | Invoke-Expression
```

### Linux
Run in terminal:

```sh
corepack enable pnpm
```

Or via standalone curl script (if Corepack is not available):

```sh
curl -fsSL https://get.pnpm.io/install.sh | sh -
source ~/.bashrc
```
*(Note: If you use Zsh, run `source ~/.zshrc` instead).*

---

## Install dependencies (linked from global store):

```sh
pnpm install
```

## Start a development server:

```sh
pnpm dev

# or to expose port
pnpm dev --port 3000 --host
```

## Build production assets:

```sh
pnpm build
```
