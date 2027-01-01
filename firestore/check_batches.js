const fs = require("fs");
const data = JSON.parse(fs.readFileSync("e:\\gurukuldesk\\firestore\\seed_batches_bundle.json", "utf8"));
const batches = data.batches;
console.log("Total batches:", batches.length);
console.log("All isEnabled:", batches.every(b => b.isEnabled !== false));
batches.forEach((b, i) => {
  console.log("Batch " + (i+1) + ": " + b.title + " - isEnabled: " + b.isEnabled);
});