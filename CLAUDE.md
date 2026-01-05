# Development Workflow

When implementing a new feature:

## 1. Create Feature Branch

```bash
git checkout -b feature/<feature-name>
```

- Branch from master
- Use descriptive branch names (e.g., `feature/multi-mode-teaching`)

## 2. Implement in Small Commits

- Make atomic commits with clear messages
- Commit frequently as you complete logical units
- Keep each commit focused on one logical change

## 3. Raise Pull Request

```bash
git push -u origin feature/<feature-name>
gh pr create
```

- Include a summary of changes
- Add a test plan describing how to verify the changes

## 4. Address Code Review

```bash
# View PR comments
gh pr view <pr-number> --comments

# After making changes
git add .
git commit -m "Address review feedback: <description>"
git push
```

- Read and address all review comments
- Push updates to the same branch
- Respond to comments explaining changes made
