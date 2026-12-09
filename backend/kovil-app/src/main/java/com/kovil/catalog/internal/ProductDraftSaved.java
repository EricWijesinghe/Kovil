package com.kovil.catalog.internal;

import java.util.UUID;

/** Published after a seller draft is created or edited; drives the machine translation (S-06). */
record ProductDraftSaved(UUID publicId) {}
