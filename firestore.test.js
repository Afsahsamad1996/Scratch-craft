const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_maker_123";
const BOB_UID = "bob_maker_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Milo Studio",
    makerCharacterName: "Milo the Atelier Maker",
    makerCharacterStyle: "Warm 3D clay workshop maker in terracotta apron with brass goggles",
    preferredAesthetic: "Warm Minimalist Craft",
    cityOrRegion: "Portland, OR",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validProject(uid, ts) {
  return {
    userId: uid,
    title: "Fluted Amber Bottle Brass Table Lamp",
    sourceItem: "Empty ribbed glass olive oil bottle",
    aestheticStyle: "Warm Minimalist Craft",
    mode: "UPGRADE",
    competenceScore: 92,
    competenceSummary: "High resale appeal and repeatable glass-drilling + brass wiring skills.",
    makerCharacterName: "Milo the Atelier Maker",
    makerCharacterLook: "Terracotta apron, brass goggles, warm cream workbench lighting",
    materials: [
      {
        name: "Brass E26 lamp socket kit",
        quantity: "1 kit",
        freeSourceTip: "Salvage from a broken thrift-store lamp or local Buy Nothing group",
        localStoreQuery: "brass lamp socket kit hardware store",
        estimatedCostUsd: 9.5,
        acquired: false,
      },
    ],
    steps: [
      {
        stepNumber: 1,
        title: "Clean & Prep Glass Bottle",
        instruction: "Soak bottle in warm soapy water to strip labels cleanly.",
        videoOverlayCaption: "STEP 1: Soak 15 min for a crystal-clean base",
        characterAction: "Milo holds the gleaming amber glass bottle up to morning sunlight",
        visualPrompt: "Warm Pinterest studio workbench, maker hands cleaning ribbed amber glass bottle",
        arMarkerHint: "Align brass neck ring 2cm above bottle shoulder",
        done: false,
      },
    ],
    viralStrategy: {
      hookLine: "I turned a $0 kitchen bottle into a $95 boutique brass lamp",
      videoTitle: "From Trash to $95 Pinterest Lamp (From Scratch)",
      captionTemplate: "Watch every stage from salvage to warm glow. Comment LAMP for the parts list!",
      hashtags: ["#DIYHomeDecor", "#UpcycleFromScratch", "#PinterestDIY"],
      targetAudience: "Renters, cozy interior lovers, and handmade home decor buyers on Etsy & Pinterest",
      bestMarketplaces: ["Etsy", "Pinterest Shop", "Local Makers Market"],
      suggestedPriceUsd: 95.0,
      estimatedMaterialCostUsd: 14.0,
      viralScore: 94,
      contentPillars: ["Before/After Hook", "ASMR Build Clips", "Cost vs Value Reveal"],
    },
    status: "DRAFT",
    pinned: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write profiles or projects", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validProject(ALICE_UID, now))
  );
});

test("Owner can create, read, and partially update their maker profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cityOrRegion: "Seattle, WA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt tamper
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cityOrRegion: "Austin, TX",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can create, list, partially update, and delete craft projects", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const projRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects")
    .doc("proj_lamp_1");

  await assertSucceeds(projRef.set(validProject(ALICE_UID, created)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );

  // Action 1: Toggle pin
  await assertSucceeds(
    projRef.update({
      pinned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 2: Update steps and status
  const updatedSteps = [
    {
      stepNumber: 1,
      title: "Clean & Prep Glass Bottle",
      instruction: "Soak bottle in warm soapy water to strip labels cleanly.",
      videoOverlayCaption: "STEP 1: Soak 15 min for a crystal-clean base",
      characterAction: "Milo holds the gleaming amber glass bottle up to morning sunlight",
      visualPrompt: "Warm Pinterest studio workbench, maker hands cleaning ribbed amber glass bottle",
      arMarkerHint: "Align brass neck ring 2cm above bottle shoulder",
      done: true,
    },
  ];
  await assertSucceeds(
    projRef.update({
      steps: updatedSteps,
      status: "READY_TO_SELL",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow field injection
  await assertFails(
    projRef.update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject writing @DocumentId 'id' inside payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_bad_id")
      .set({
        id: "proj_bad_id",
        ...validProject(ALICE_UID, created),
      })
  );

  await assertSucceeds(projRef.delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created));
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("alice_proj")
      .set(validProject(ALICE_UID, created));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("alice_proj")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("alice_proj")
      .update({ pinned: true, updatedAt: new Date(Date.now() - 1000) })
  );
});
