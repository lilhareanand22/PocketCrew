# Fundamental principles

- Write clean, simple and readable code
- Implement features in the simplest possible way
- Keep files small and focused
- Use clear, consistent naming
- Write simple, clean and modular code
- Use clear and easy-to-understand language. Write in short sentences.

# Error Fixing

- Do not jump to conclusions. Consider multiple possible causes before deciding.
- Explain the problem in plain English
- Make minimal necessary changes, changing as few lines as possible to fix the error
- In case of strange error you are not able to understand inform the user that he might need to consult other tools.

# Building Process

- To build the project run the command ./gradlew assembleDebug

# Comments

- Do not randomly delete comments. If you realise that a
  comment is outdated inform the user to verify it before deleting.

## Verification
- Claude Code hooks run `verifyAll` automatically; do not run it by hand.
- If hooks are not active, run `./gradlew verifyAll` (Windows: `gradlew.bat verifyAll`) after each code change.
- If `verifyAll` fails, do not auto-fix it. Summarize the failure, show the error log and wait for approval. After fixing it, explain the solution.
