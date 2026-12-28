// Helper CLI to generate a salted scrypt hash for AMIR_ADMIN_PASSWORD_HASH.
// Usage: node hash-password.js
const crypto = require("crypto");
const readline = require("readline");

const rl = readline.createInterface({ input: process.stdin, output: process.stdout });
rl.question("Enter admin password to hash: ", (pw) => {
  rl.close();
  if (!pw || pw.length < 6) {
    console.error("Password must be at least 6 characters.");
    process.exit(1);
  }
  const salt = crypto.randomBytes(16).toString("hex");
  const hash = crypto.scryptSync(pw, salt, 64).toString("hex");
  console.log(`\nSet in your environment (.env or Docker env):\nAMIR_ADMIN_PASSWORD_HASH=${salt}:${hash}\n`);
});
