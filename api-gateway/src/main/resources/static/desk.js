(function () {
  var tokenKey = "shield.token";
  var nameKey = "shield.name";
  var token = sessionStorage.getItem(tokenKey) || "";
  var csrfHeader = "X-XSRF-TOKEN";
  var csrfToken = "";
  var hotPolicy = "";
  var hotClaim = "";
  var knownStatus = {};
  var knownNotices = {};
  var noticesReady = false;
  var policies = [];
  var claims = [];
  var poll = null;

  var login = document.getElementById("login");
  var desk = document.getElementById("desk");
  var who = document.getElementById("who");
  var policyList = document.getElementById("policies");
  var claimList = document.getElementById("claims");
  var backdrop = document.getElementById("backdrop");
  var dialogTitle = document.getElementById("dialog-title");
  var dialogBody = document.getElementById("dialog-body");
  var photo = document.getElementById("photo");
  var photoImg = document.getElementById("photo-img");

  function money(value) {
    var amount = Number(value);
    if (!Number.isFinite(amount)) return String(value || "");
    return "LKR " + amount.toLocaleString("en-LK");
  }

  function showDesk() {
    login.hidden = true;
    desk.hidden = false;
    who.textContent = "Signed in as " + (sessionStorage.getItem(nameKey) || "");
    refreshPolicies();
    refreshClaims(false);
    noticesReady = false;
    knownNotices = {};
    primeNotices();
    if (poll) clearInterval(poll);
    poll = setInterval(watchNotices, 3000);
  }

  function showLogin() {
    if (poll) clearInterval(poll);
    noticesReady = false;
    knownNotices = {};
    token = "";
    sessionStorage.removeItem(tokenKey);
    sessionStorage.removeItem(nameKey);
    desk.hidden = true;
    login.hidden = false;
    closeDialog();
  }

  async function loadCsrf() {
    var response = await fetch("/api/csrf", { credentials: "same-origin" });
    if (!response.ok) return;
    var body = await response.json();
    csrfHeader = body.headerName || csrfHeader;
    csrfToken = body.token || "";
  }

  async function api(path, options) {
    var opts = options || {};
    var method = (opts.method || "GET").toUpperCase();
    if (method !== "GET" && method !== "HEAD") await loadCsrf();
    var headers = Object.assign({}, opts.headers || {});
    if (csrfToken) headers[csrfHeader] = csrfToken;
    if (token) headers.Authorization = "Bearer " + token;
    var response = await fetch(path, {
      method: method,
      credentials: "same-origin",
      headers: headers,
      body: opts.body
    });
    if (response.status === 401 && path !== "/api/login") {
      showLogin();
      throw new Error("Sign in required");
    }
    return response;
  }

  async function readError(response) {
    try {
      var body = await response.json();
      return body.message || body.detail || body.error || "The request was not accepted.";
    } catch (ex) {
      return "The request was not accepted.";
    }
  }

  function holderFor(policyNumber) {
    return policies.find(function (policy) { return policy.policyNumber === policyNumber; });
  }

  function claimsFor(policyNumber) {
    return claims.filter(function (claim) { return claim.policyNumber === policyNumber; });
  }

  function openPhoto(url) {
    if (!url) return;
    photoImg.src = url;
    photo.hidden = false;
  }

  function closePhoto() {
    photo.hidden = true;
    photoImg.removeAttribute("src");
  }

  function thumbnail(url) {
    if (!url) {
      var empty = document.createElement("span");
      empty.className = "pending";
      empty.textContent = "No photo";
      return empty;
    }
    var button = document.createElement("button");
    button.type = "button";
    button.className = "thumb-btn";
    button.setAttribute("aria-label", "View photograph");
    var image = document.createElement("img");
    image.src = url;
    image.alt = "";
    button.append(image);
    button.addEventListener("click", function (event) {
      event.stopPropagation();
      openPhoto(url);
    });
    return button;
  }

  var holdOpen = false;

  function closeDialog() {
    holdOpen = false;
    backdrop.hidden = true;
  }

  function openDialog(title, node, keepOpen) {
    holdOpen = !!keepOpen;
    dialogTitle.textContent = title;
    dialogBody.replaceChildren(node);
    backdrop.hidden = false;
  }

  function details(rows) {
    var list = document.createElement("dl");
    list.className = "kv";
    rows.forEach(function (pair) {
      var term = document.createElement("dt");
      term.textContent = pair[0];
      var value = document.createElement("dd");
      value.textContent = pair[1] || "—";
      list.append(term, value);
    });
    return list;
  }

  function actions(primaryLabel, onPrimary) {
    var bar = document.createElement("div");
    bar.className = "actions";
    var close = document.createElement("button");
    close.type = "button";
    close.className = "ghost";
    close.textContent = "Close";
    close.addEventListener("click", closeDialog);
    bar.append(close);
    if (primaryLabel) {
      var go = document.createElement("button");
      go.type = "button";
      go.className = "primary";
      go.textContent = primaryLabel;
      var busy = false;
      go.addEventListener("click", async function () {
        if (busy) return;
        busy = true;
        go.disabled = true;
        try {
          await onPrimary();
        } finally {
          busy = false;
          if (go.isConnected) go.disabled = false;
        }
      });
      bar.append(go);
    }
    return bar;
  }

  function field(id, label, value, type) {
    var lab = document.createElement("label");
    lab.htmlFor = id;
    lab.textContent = label;
    var input = document.createElement("input");
    input.id = id;
    input.value = value || "";
    if (type) input.type = type;
    return { lab: lab, input: input };
  }

  function renderPolicies() {
    policyList.replaceChildren();
    policies.forEach(function (policy) {
      var item = document.createElement("li");
      var button = document.createElement("button");
      button.type = "button";
      button.className = "row holder-row" + (policy.policyNumber === hotPolicy ? " row-hot" : "");
      var number = document.createElement("span");
      number.className = "id";
      number.textContent = policy.policyNumber;
      var name = document.createElement("span");
      name.textContent = policy.holderName;
      var vehicle = document.createElement("span");
      vehicle.className = "muted";
      vehicle.textContent = policy.vehicleRegistration || "—";
      var status = document.createElement("span");
      status.textContent = policy.status;
      button.append(number, name, vehicle, status);
      button.addEventListener("click", function () { showPolicy(policy); });
      item.append(button);
      policyList.append(item);
    });
  }

  function renderClaims() {
    claimList.replaceChildren();
    if (!claims.length) {
      var empty = document.createElement("p");
      empty.className = "empty";
      empty.textContent = "No claims yet.";
      claimList.append(empty);
      return;
    }
    claims.forEach(function (claim) {
      var item = document.createElement("li");
      item.append(claimLine(claim, claim.claimId === hotClaim));
      claimList.append(item);
    });
  }

  function claimLine(claim, hot) {
    var line = document.createElement("div");
    line.className = "claim-line" + (hot ? " row-hot" : "");
    line.tabIndex = 0;
    var text = document.createElement("span");
    var holder = holderFor(claim.policyNumber);
    var title = document.createElement("span");
    title.className = "id";
    title.textContent = claim.policyNumber + (holder ? " · " + holder.holderName : "");
    var meta = document.createElement("span");
    meta.className = "muted";
    meta.textContent = [claim.status, claim.severity, claim.costBand].filter(Boolean).join(" · ");
    text.append(title, document.createElement("br"), meta);
    line.append(thumbnail(claim.imageUrl), text);
    line.addEventListener("click", function () { showClaim(claim); });
    line.addEventListener("keydown", function (event) {
      if (event.key === "Enter") showClaim(claim);
    });
    return line;
  }

  function showPolicy(policy) {
    var wrap = document.createElement("div");
    wrap.dataset.policyNumber = policy.policyNumber;
    wrap.append(details([
      ["Policy number", policy.policyNumber],
      ["Full name", policy.holderName],
      ["Vehicle", policy.vehicleRegistration],
      ["Status", policy.status],
      ["Cover limit", money(policy.coverLimit)],
      ["Deductible", money(policy.deductible)]
    ]));
    var heading = document.createElement("p");
    heading.className = "section-label";
    heading.textContent = "Claims";
    wrap.append(heading);
    var owned = claimsFor(policy.policyNumber);
    if (!owned.length) {
      var none = document.createElement("p");
      none.className = "empty";
      none.textContent = "No claims for this holder yet.";
      wrap.append(none);
    } else {
      owned.forEach(function (claim) { wrap.append(claimLine(claim, claim.claimId === hotClaim)); });
    }
    wrap.append(actions());
    openDialog(policy.holderName, wrap);
  }

  function showClaim(claim) {
    var wrap = document.createElement("div");
    wrap.dataset.claimId = claim.claimId;
    var holder = holderFor(claim.policyNumber);
    wrap.append(details([
      ["Policy number", claim.policyNumber],
      ["Full name", holder ? holder.holderName : ""],
      ["Vehicle", holder ? holder.vehicleRegistration : ""],
      ["Status", claim.status],
      ["Severity", claim.severity],
      ["Cost band", claim.costBand]
    ]));
    if (claim.imageUrl) {
      var preview = document.createElement("button");
      preview.type = "button";
      preview.className = "preview";
      preview.setAttribute("aria-label", "View photograph");
      var image = document.createElement("img");
      image.src = claim.imageUrl;
      image.alt = "Claim photograph";
      preview.append(image);
      preview.addEventListener("click", function () { openPhoto(claim.imageUrl); });
      wrap.append(preview);
    } else {
      var waiting = document.createElement("p");
      waiting.className = "empty";
      waiting.textContent = "Photograph appears here after assessment.";
      wrap.append(waiting);
    }
    wrap.append(actions());
    var title = holder ? holder.holderName : claim.policyNumber;
    openDialog(title, wrap);
  }

  async function primeNotices() {
    var response = await api("/api/notifications");
    if (!response.ok) return;
    var notices = await response.json();
    notices.forEach(function (notice) { knownNotices[notice.claimId] = true; });
    noticesReady = true;
  }

  async function watchNotices() {
    var response = await api("/api/notifications");
    if (!response.ok) return;
    var notices = await response.json();
    if (!noticesReady) {
      notices.forEach(function (notice) { knownNotices[notice.claimId] = true; });
      noticesReady = true;
      return;
    }
    var arrived = false;
    notices.forEach(function (notice) {
      if (knownNotices[notice.claimId]) return;
      knownNotices[notice.claimId] = true;
      hotClaim = notice.claimId;
      arrived = true;
    });
    if (arrived) await refreshClaims(true);
  }

  async function refreshPolicies() {
    var response = await api("/api/policies");
    if (!response.ok) return;
    policies = await response.json();
    renderPolicies();
  }

  async function refreshClaims(fromPoll) {
    var response = await api("/api/claims");
    if (!response.ok) return;
    var next = await response.json();
    if (fromPoll) {
      next.forEach(function (claim) {
        var id = claim.claimId;
        if (knownStatus[id] && knownStatus[id] !== claim.status) hotClaim = id;
      });
    }
    next.forEach(function (claim) { knownStatus[claim.claimId] = claim.status; });
    claims = next;
    renderClaims();
    if (!backdrop.hidden && dialogBody.firstChild && hotClaim) {
      var openClaim = claims.find(function (claim) { return claim.claimId === hotClaim; });
      if (dialogBody.firstChild.dataset.claimId === hotClaim && openClaim) showClaim(openClaim);
      var openPolicy = dialogBody.firstChild.dataset.policyNumber;
      if (openPolicy && openClaim && openClaim.policyNumber === openPolicy) {
        var holder = holderFor(openPolicy);
        if (holder) showPolicy(holder);
      }
    }
  }

  function addPolicy() {
    var wrap = document.createElement("div");
    var number = field("policy-number", "Policy number", "SM-10003");
    var name = field("holder-name", "Full name", "");
    var vehicle = field("vehicle", "Vehicle", "");
    var cover = field("cover", "Cover limit", "4000000");
    var deductible = field("deductible", "Deductible", "25000");
    var error = document.createElement("p");
    error.className = "error";
    error.hidden = true;
    wrap.append(number.lab, number.input, name.lab, name.input, vehicle.lab, vehicle.input, cover.lab, cover.input, deductible.lab, deductible.input, error);
    wrap.append(actions("Create", async function () {
      error.hidden = true;
      var response = await api("/api/policies", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          policyNumber: number.input.value.trim(),
          holderName: name.input.value.trim(),
          vehicleRegistration: vehicle.input.value.trim(),
          status: "ACTIVE",
          coverLimit: Number(cover.input.value.trim()),
          deductible: Number(deductible.input.value.trim())
        })
      });
      if (!response.ok) {
        error.hidden = false;
        error.textContent = await readError(response);
        return;
      }
      var created = await response.json();
      hotPolicy = created.policyNumber;
      hotClaim = "";
      closeDialog();
      await refreshPolicies();
    }));
    openDialog("Add policy holder", wrap, true);
    number.input.focus();
  }

  function addClaim() {
    var wrap = document.createElement("div");
    var label = document.createElement("label");
    label.htmlFor = "claim-policy";
    label.textContent = "Policy";
    var select = document.createElement("select");
    select.id = "claim-policy";
    policies.filter(function (policy) { return policy.status === "ACTIVE"; }).forEach(function (policy) {
      var option = document.createElement("option");
      option.value = policy.policyNumber;
      option.textContent = policy.policyNumber + " · " + policy.holderName;
      select.append(option);
    });
    var photoLabel = document.createElement("label");
    photoLabel.htmlFor = "claim-photo";
    photoLabel.textContent = "Photo";
    var photo = document.createElement("input");
    photo.id = "claim-photo";
    photo.type = "file";
    photo.accept = "image/*";
    var error = document.createElement("p");
    error.className = "error";
    error.hidden = true;
    wrap.append(label, select, photoLabel, photo, error);
    wrap.append(actions("Submit", async function () {
      if (!photo.files || !photo.files.length) {
        error.hidden = false;
        error.textContent = "Choose a photo.";
        return;
      }
      var body = new FormData();
      body.append("policyNumber", select.value);
      body.append("photo", photo.files[0]);
      var response = await api("/api/claims", { method: "POST", body: body });
      if (!response.ok) {
        error.hidden = false;
        error.textContent = await readError(response);
        return;
      }
      var created = await response.json();
      hotClaim = created.claimId;
      hotPolicy = "";
      knownStatus[created.claimId] = created.status;
      closeDialog();
      await refreshClaims(false);
    }));
    openDialog("Submit a claim", wrap, true);
  }

  var signingIn = false;
  document.getElementById("login-form").addEventListener("submit", async function (event) {
    event.preventDefault();
    if (signingIn) return;
    signingIn = true;
    var submit = event.target.querySelector("button");
    submit.disabled = true;
    var error = document.getElementById("login-error");
    error.hidden = true;
    try {
    await loadCsrf();
    var headers = { "Content-Type": "application/json" };
    headers[csrfHeader] = csrfToken;
    var response = await fetch("/api/login", {
      method: "POST",
      credentials: "same-origin",
      headers: headers,
      body: JSON.stringify({
        userId: document.getElementById("user-id").value.trim(),
        password: document.getElementById("password").value
      })
    });
    if (!response.ok) {
      error.hidden = false;
      error.textContent = await readError(response);
      return;
    }
    var body = await response.json();
    token = body.token;
    sessionStorage.setItem(tokenKey, token);
    sessionStorage.setItem(nameKey, body.fullName);
    showDesk();
    } finally {
      signingIn = false;
      submit.disabled = false;
    }
  });

  document.addEventListener("keydown", function (event) {
    if (event.key !== "Escape") return;
    if (!photo.hidden) closePhoto();
    else if (!backdrop.hidden && !holdOpen) closeDialog();
  });
  document.getElementById("photo-close").addEventListener("click", closePhoto);
  photo.addEventListener("click", function (event) {
    if (event.target === photo) closePhoto();
  });
  document.getElementById("sign-out").addEventListener("click", showLogin);
  document.getElementById("add-policy").addEventListener("click", addPolicy);
  document.getElementById("add-claim").addEventListener("click", addClaim);
  backdrop.addEventListener("click", function (event) {
    if (event.target === backdrop && !holdOpen) closeDialog();
  });

  loadCsrf().finally(function () {
    if (token) showDesk();
  });
})();
