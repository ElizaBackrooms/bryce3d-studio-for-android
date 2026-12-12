const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_bryce_123";
const BOB_UID = "bob_bryce_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validScenePayload(userId, overrides = {}) {
  const nowPast = new Date(Date.now() - 2000);
  return {
    userId,
    name: "Sunset Chrome Lake",
    objectCount: 2,
    camera: {
      tx: 0,
      ty: 1.3,
      tz: -1.0,
      yaw: -18,
      pitch: 12,
      distance: 10.2,
      fov: 46,
      viewMode: "DIRECTOR",
    },
    sky: {
      name: "Golden Sunset",
      sunAzimuth: -32,
      sunElevation: 16,
      zenithColor: 0xff0d2847,
      horizonColor: 0xfff2994a,
      hazeDensity: 0.36,
      fogDensity: 0.016,
      fogColor: 0xffd8885c,
      cloudCover: 0.48,
      cloudAltitude: 1.0,
      sunGlow: 1.25,
      starsEnabled: false,
    },
    objects: [
      { objId: "water_plane", name: "Alpine Lake", type: "WATER_PLANE", px: 0, py: 0, pz: 0 },
      { objId: "chrome_orb", name: "Chrome Sphere", type: "SPHERE", px: -1.35, py: 1.55, pz: 0.4 },
    ],
    thumbnailBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAAB",
    createdAt: nowPast,
    updatedAt: nowPast,
    ...overrides,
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

test("Unauthenticated user cannot read, list, or create scenes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("scenes").get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("scenes")
      .doc("scene_unauth")
      .set(validScenePayload(ALICE_UID))
  );
});

test("Authenticated owner: valid Kotlin create, list (empty & non-empty), update, rename, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const scenesRef = aliceDb.collection("users").doc(ALICE_UID).collection("scenes");

  // Empty subcollection list must succeed
  await assertSucceeds(scenesRef.get());

  // Create without optional thumbnailBase64 (mirrors Kotlin filterValues { it != null })
  const payloadNoThumb = validScenePayload(ALICE_UID);
  delete payloadNoThumb.thumbnailBase64;
  await assertSucceeds(scenesRef.doc("scene_01").set(payloadNoThumb));

  // Create with optional thumbnailBase64
  await assertSucceeds(scenesRef.doc("scene_02").set(validScenePayload(ALICE_UID)));

  // List & get succeed
  await assertSucceeds(scenesRef.get());
  await assertSucceeds(scenesRef.doc("scene_02").get());

  // Action 1: Full scene edit partial update (createdAt preserved)
  await assertSucceeds(
    scenesRef.doc("scene_02").update({
      name: "Sunset Chrome Lake v2",
      objectCount: 1,
      camera: { tx: 0, ty: 1.5, tz: 0, yaw: 10, pitch: 20, distance: 9, fov: 45, viewMode: "CAMERA" },
      sky: { name: "Alpine Noon", sunAzimuth: 42, sunElevation: 56, starsEnabled: false },
      objects: [{ objId: "chrome_orb", name: "Chrome Sphere", type: "SPHERE" }],
      thumbnailBase64: "updated_thumb_b64",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Action 2: Rename-only partial update
  await assertSucceeds(
    scenesRef.doc("scene_02").update({
      name: "Renamed Alpine Vista",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Delete succeeds
  await assertSucceeds(scenesRef.doc("scene_01").delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's scenes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("scenes")
      .doc("alice_scene")
      .set(validScenePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceScenes = bobDb.collection("users").doc(ALICE_UID).collection("scenes");

  await assertFails(aliceScenes.get());
  await assertFails(aliceScenes.doc("alice_scene").get());
  await assertFails(aliceScenes.doc("bob_inject").set(validScenePayload(BOB_UID)));
  await assertFails(aliceScenes.doc("alice_scene").update({ name: "Hijacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceScenes.doc("alice_scene").delete());
});

test("Hardened Red Team checks: shadow fields, @DocumentId id key, future timestamps, immutable createdAt, invalid counts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const scenesRef = aliceDb.collection("users").doc(ALICE_UID).collection("scenes");

  // Reject unexpected @DocumentId 'id' key or shadow field
  await assertFails(scenesRef.doc("bad_id_key").set(validScenePayload(ALICE_UID, { id: "bad_id_key" })));
  await assertFails(scenesRef.doc("shadow_field").set(validScenePayload(ALICE_UID, { isAdmin: true })));

  // Reject spoofed userId
  await assertFails(scenesRef.doc("spoof_uid").set(validScenePayload(BOB_UID)));

  // Reject future tampered timestamp
  await assertFails(
    scenesRef.doc("future_ts").set(validScenePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Reject mismatched objectCount vs objects.size()
  await assertFails(scenesRef.doc("bad_count").set(validScenePayload(ALICE_UID, { objectCount: 5 })));

  // Reject empty or >80 char scene name
  await assertFails(scenesRef.doc("empty_name").set(validScenePayload(ALICE_UID, { name: "" })));
  await assertFails(scenesRef.doc("long_name").set(validScenePayload(ALICE_UID, { name: "x".repeat(81) })));

  // Create valid doc, then test immutable createdAt & shadow update rejection
  await assertSucceeds(scenesRef.doc("good_scene").set(validScenePayload(ALICE_UID)));
  await assertFails(
    scenesRef.doc("good_scene").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    scenesRef.doc("good_scene").update({
      name: "Shadow Update",
      ghostField: "evil",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
