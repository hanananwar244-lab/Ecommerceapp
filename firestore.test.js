const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayesha Khan",
      notificationsEnabled: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("wishlist").get()
  );
});

test("User profile create, partial update, immutable guards, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayesha Khan",
      email: "ayesha@example.com",
      notificationsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phone: "+923001234567",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt or userId mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost key fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write fail; user collection list fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Addresses, wishlist, orders, and notifications follow Kotlin payloads and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Address create & update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("addresses")
      .doc("addr_1")
      .set({
        userId: ALICE_UID,
        label: "Home",
        fullName: "Ayesha Khan",
        phone: "+923001234567",
        province: "Punjab",
        city: "Lahore",
        area: "DHA Phase 5",
        streetAddress: "House 14-B, Street 6, Sector K",
        postalCode: "54792",
        defaultAddress: true,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("addresses")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("addresses").get()
  );

  // Wishlist create, list, and delete
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("wishlist")
      .doc("prod_9001")
      .set({
        userId: ALICE_UID,
        productHandle: "ivory-silk-embroidered-3pc",
        title: "Ivory Silk Embroidered 3PC",
        pricePkr: 14500,
        compareAtPricePkr: 17500,
        imageUrl: "https://cdn.shopify.com/sample.jpg",
        availableForSale: true,
        vendor: "Dawood Designers",
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("wishlist").get()
  );

  // Reject extra @DocumentId 'id' key
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("wishlist")
      .doc("prod_9002")
      .set({
        id: "prod_9002",
        userId: ALICE_UID,
        productHandle: "velvet-shawl-suit",
        title: "Velvet Shawl Suit",
        pricePkr: 22000,
        availableForSale: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Order create succeeds, delete rejected
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ord_1001")
      .set({
        userId: ALICE_UID,
        orderNumber: "DD-1001",
        checkoutUrl: "https://dawooddesigners.com/checkouts/cn/abc",
        subtotalPkr: 14500,
        shippingPkr: 250,
        totalPkr: 14750,
        paymentMethod: "Cash on Delivery (COD)",
        financialStatus: "PENDING",
        fulfillmentStatus: "UNFULFILLED",
        shippingAddressSummary: "House 14-B, DHA Phase 5, Lahore, Punjab",
        itemCount: 1,
        itemsSummary: "Ivory Silk Embroidered 3PC x1",
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .doc("ord_1001")
      .delete()
  );

  // Notification create & mark read
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .set({
        userId: ALICE_UID,
        title: "New Winter Velvet Drop",
        body: "Explore the stitched velvet capsule now.",
        type: "COLLECTION",
        targetId: "velvet-collection",
        readStatus: false,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .update({
        readStatus: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );
  // Tampered future timestamp rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_2")
      .set({
        userId: ALICE_UID,
        title: "Future Promo",
        body: "Invalid future time",
        type: "PROMO",
        readStatus: false,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("Public product reviews allow scoped reads and strictly enforce owner writes and validation", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const reviewId = "rev_ivory_silk_alice_uid_123";

  // Unauthenticated users cannot create reviews
  await assertFails(
    unauthDb.collection("reviews").doc(reviewId).set({
      userId: ALICE_UID,
      productHandle: "ivory-silk-embroidered-3pc",
      authorName: "Guest",
      rating: 5,
      comment: "Beautiful embroidery!",
      verifiedPurchase: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Authenticated user can create own review with customer photos & Pakistani fashion aspects
  await assertSucceeds(
    aliceDb.collection("reviews").doc(reviewId).set({
      userId: ALICE_UID,
      productHandle: "ivory-silk-embroidered-3pc",
      authorName: "Ayesha Khan",
      rating: 5,
      comment: "Fabric quality and stitching are superb.",
      photoUrls: ["data:image/jpeg;base64,/9j/4AAQSkZJRg=="],
      fabricAspects: ["Fabric Quality", "Stitching"],
      verifiedPurchase: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject more than 2 review photos
  await assertFails(
    aliceDb.collection("reviews").doc("rev_too_many_photos").set({
      userId: ALICE_UID,
      productHandle: "ivory-silk-embroidered-3pc",
      authorName: "Ayesha Khan",
      rating: 5,
      comment: "Testing photo limit enforcement.",
      photoUrls: ["p1", "p2", "p3"],
      verifiedPurchase: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Scoped query by productHandle succeeds for guests and other users; unfiltered list fails
  await assertSucceeds(
    unauthDb.collection("reviews").where("productHandle", "==", "ivory-silk-embroidered-3pc").get()
  );
  await assertFails(unauthDb.collection("reviews").get());

  // Bob cannot modify or delete Alice's review
  await assertFails(
    bobDb.collection("reviews").doc(reviewId).update({
      rating: 1,
      comment: "Tampered rating",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("reviews").doc(reviewId).delete());

  // Alice cannot elevate verifiedPurchase or change productHandle on update
  await assertFails(
    aliceDb.collection("reviews").doc(reviewId).update({
      productHandle: "other-product",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("reviews").doc(reviewId).update({
      verifiedPurchase: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can update rating, comment, photos, and fabricAspects
  await assertSucceeds(
    aliceDb.collection("reviews").doc(reviewId).update({
      rating: 4,
      comment: "Updated review: lovely tailoring and quick delivery.",
      photoUrls: ["data:image/jpeg;base64,/9j/4AAQSkZJRg==", "data:image/jpeg;base64,/9j/2w=="],
      fabricAspects: ["Embroidery", "Color Accuracy"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

