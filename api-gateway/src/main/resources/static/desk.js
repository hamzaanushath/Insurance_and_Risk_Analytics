(function () {
  var tokenKey = "shield.token";
  var nameKey = "shield.name";
  var token = sessionStorage.getItem(tokenKey) || "";
  var csrfHeader = "X-XSRF-TOKEN";
  var csrfToken = "";
  var hotPolicy = "";
  var hotClaim = "";
  var policies = [];
  var claims = [];
  var knownNotices = {};
  var noticesReady = false;
  var noticePoll = null;
  var watchingNotices = false;
  var glowUntil = {};
  var glowTimers = {};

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

  function submittedLabel(value) {
    if (!value) return "";
    var date = new Date(value);
    if (Number.isNaN(date.getTime())) return String(value);
    return date.toLocaleString("en-LK", { dateStyle: "medium", timeStyle: "short" });
  }

  function compareClaims(left, right) {
    var leftTime = left.submittedAt || "";
    var rightTime = right.submittedAt || "";
    if (leftTime !== rightTime) return leftTime < rightTime ? 1 : -1;
    var leftId = String(left.claimId || "");
    var rightId = String(right.claimId || "");
    if (leftId === rightId) return 0;
    return leftId < rightId ? 1 : -1;
  }

  function placeClaim(list, claim) {
    var rest = list.filter(function (row) { return row.claimId !== claim.claimId; });
    var index = rest.findIndex(function (row) { return compareClaims(claim, row) < 0; });
    if (index < 0) rest.push(claim);
    else rest.splice(index, 0, claim);
    return rest;
  }

  function showDesk() {
    login.hidden = true;
    desk.hidden = false;
    who.textContent = "Signed in as " + (sessionStorage.getItem(nameKey) || "");
    refreshPolicies();
    refreshClaims().finally(function () {
      if (token) startNotices();
    });
  }

  function showLogin() {
    stopNotices();
    hotClaim = "";
    hotPolicy = "";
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
    dialogBody.replaceChildren();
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
      item.append(claimLine(claim));
      claimList.append(item);
    });
  }

  function fact(label, value) {
    var row = document.createElement("span");
    row.className = "claim-fact";
    if (label) {
      var name = document.createElement("span");
      name.className = "claim-label";
      name.textContent = label;
      row.append(name);
    }
    var text = document.createElement("span");
    text.textContent = value || "";
    if (!label) text.className = "muted";
    row.append(text);
    return row;
  }

  function claimLine(claim) {
    var line = document.createElement("div");
    var hot = claim.claimId === hotClaim;
    var notice = isGlowing(claim.claimId);
    line.className = "claim-line" + (hot ? " row-hot" : "") + (notice ? " row-notice" : "");
    line.dataset.claimId = claim.claimId;
    line.tabIndex = 0;
    var text = document.createElement("span");
    text.className = "claim-facts";
    var holder = holderFor(claim.policyNumber);
    var holderName = holder && holder.holderName ? holder.holderName : claim.policyNumber;
    var claimId = claim.claimNumber || claim.claimId || "";
    var when = submittedLabel(claim.submittedAt);
    text.append(
      fact("Policy Holder:", holderName),
      fact("Claim ID and Date:", [claimId, when].filter(Boolean).join(" · ")),
      fact("", [claim.status, claim.severity, claim.costBand].filter(Boolean).join(" · "))
    );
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
      owned.forEach(function (claim) { wrap.append(claimLine(claim)); });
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
      ["Claim number", claim.claimNumber || ""],
      ["Submitted", submittedLabel(claim.submittedAt)],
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

  function startNotices() {
    stopNotices();
    watchNotices();
    noticePoll = setInterval(watchNotices, 3000);
  }

  function stopNotices() {
    if (noticePoll) clearInterval(noticePoll);
    noticePoll = null;
    noticesReady = false;
    knownNotices = {};
    watchingNotices = false;
    Object.keys(glowTimers).forEach(function (id) { clearTimeout(glowTimers[id]); });
    glowTimers = {};
    glowUntil = {};
  }

  function isGlowing(claimId) {
    return glowUntil[claimId] > Date.now();
  }

  function markNotice(claimId) {
    glowUntil[claimId] = Date.now() + 10000;
    if (glowTimers[claimId]) clearTimeout(glowTimers[claimId]);
    glowTimers[claimId] = setTimeout(function () {
      delete glowUntil[claimId];
      delete glowTimers[claimId];
      claimNodes(claimId).forEach(function (node) { node.classList.remove("row-notice"); });
    }, 10000);
  }

  function claimNodes(claimId) {
    return [].filter.call(document.querySelectorAll(".claim-line"), function (node) {
      return node.dataset.claimId === claimId;
    });
  }

  function sameClaim(left, right) {
    return left.status === right.status
      && left.severity === right.severity
      && left.costBand === right.costBand
      && left.imageUrl === right.imageUrl
      && left.claimNumber === right.claimNumber
      && left.submittedAt === right.submittedAt
      && left.policyNumber === right.policyNumber;
  }

  function listLine(claimId) {
    var lines = claimList.querySelectorAll(".claim-line");
    for (var i = 0; i < lines.length; i++) {
      if (lines[i].dataset.claimId === claimId) return lines[i];
    }
    return null;
  }

  function paintListClaim(claim) {
    var line = claimLine(claim);
    var current = listLine(claim.claimId);
    if (current) {
      current.replaceWith(line);
      return;
    }
    var empty = claimList.querySelector(".empty");
    if (empty) empty.remove();
    var item = document.createElement("li");
    item.append(line);
    var index = claims.findIndex(function (row) { return row.claimId === claim.claimId; });
    var items = claimList.children;
    if (index <= 0 || !items.length) claimList.prepend(item);
    else if (items[index]) claimList.insertBefore(item, items[index]);
    else claimList.append(item);
  }

  function syncOpenDialog(claim) {
    if (backdrop.hidden || !dialogBody.firstChild) return;
    if (dialogBody.firstChild.dataset.claimId === claim.claimId) {
      showClaim(claim);
      return;
    }
    if (dialogBody.firstChild.dataset.policyNumber === claim.policyNumber) {
      var holder = holderFor(claim.policyNumber);
      if (holder) showPolicy(holder);
    }
  }

  async function watchNotices() {
    if (watchingNotices) return;
    watchingNotices = true;
    try {
      var response = await api("/api/notifications");
      if (!response.ok || !token) return;
      var notices = await response.json();
      if (!noticesReady) {
        var pending = [];
        notices.forEach(function (notice) {
          if (!notice.claimId) return;
          var existing = claims.find(function (claim) { return claim.claimId === notice.claimId; });
          if (existing && existing.status !== "NOTIFIED") pending.push(notice.claimId);
          else knownNotices[notice.claimId] = true;
        });
        noticesReady = true;
        for (var j = 0; j < pending.length; j++) {
          if (await refreshOneClaim(pending[j])) knownNotices[pending[j]] = true;
        }
        return;
      }
      var arrived = [];
      notices.forEach(function (notice) {
        if (!notice.claimId || knownNotices[notice.claimId]) return;
        arrived.push(notice.claimId);
      });
      for (var i = 0; i < arrived.length; i++) {
        if (await refreshOneClaim(arrived[i])) knownNotices[arrived[i]] = true;
      }
    } finally {
      watchingNotices = false;
    }
  }

  async function refreshOneClaim(claimId) {
    var response = await api("/api/claims/" + encodeURIComponent(claimId));
    if (!response.ok || !token) return false;
    var next = await response.json();
    if (!token) return false;
    if (!next || !next.claimId) return false;
    var index = claims.findIndex(function (claim) { return claim.claimId === next.claimId; });
    if (index >= 0 && sameClaim(claims[index], next)) return true;
    if (index >= 0) claims[index] = next;
    else claims = placeClaim(claims, next);
    if (hotClaim === next.claimId) hotClaim = "";
    markNotice(next.claimId);
    paintListClaim(next);
    syncOpenDialog(next);
    return true;
  }

  async function refreshPolicies() {
    var response = await api("/api/policies");
    if (!response.ok) return;
    policies = await response.json();
    renderPolicies();
    if (backdrop.hidden || holdOpen || !dialogBody.firstChild) return;
    var openPolicy = dialogBody.firstChild.dataset.policyNumber;
    if (!openPolicy) return;
    var holder = holderFor(openPolicy);
    if (holder) showPolicy(holder);
  }

  async function refreshClaims() {
    var response = await api("/api/claims");
    if (!response.ok) return;
    claims = await response.json();
    renderClaims();
    if (backdrop.hidden || !dialogBody.firstChild) return;
    var openId = dialogBody.firstChild.dataset.claimId;
    if (openId) {
      var openClaim = claims.find(function (claim) { return claim.claimId === openId; });
      if (openClaim) showClaim(openClaim);
      return;
    }
    var openPolicy = dialogBody.firstChild.dataset.policyNumber;
    if (openPolicy) {
      var holder = holderFor(openPolicy);
      if (holder) showPolicy(holder);
    }
  }

  function addPolicy() {
    var wrap = document.createElement("div");
    var note = document.createElement("p");
    note.className = "muted";
    note.textContent = "A policy number is assigned when you save.";
    var name = field("holder-name", "Full name", "");
    var vehicle = field("vehicle", "Vehicle", "");
    var cover = field("cover", "Cover limit", "4000000");
    var deductible = field("deductible", "Deductible", "25000");
    var error = document.createElement("p");
    error.className = "error";
    error.hidden = true;
    wrap.append(note, name.lab, name.input, vehicle.lab, vehicle.input, cover.lab, cover.input, deductible.lab, deductible.input, error);
    wrap.append(actions("Create", async function () {
      error.hidden = true;
      var response = await api("/api/policies", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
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
    name.input.focus();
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
      var policyNumber = select.value;
      var created = null;
      try {
        created = await response.json();
      } catch (ex) {
        created = null;
      }
      closeDialog();
      if (!created || !created.claimId) return;
      hotClaim = created.claimId;
      hotPolicy = "";
      var fresh = {
        claimId: created.claimId,
        claimNumber: created.claimNumber || "",
        policyNumber: policyNumber,
        status: created.status || "QUEUED",
        severity: "",
        costBand: "",
        imageUrl: created.imageUrl || "",
        submittedAt: created.submittedAt || ""
      };
      claims = placeClaim(claims, fresh);
      paintListClaim(fresh);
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
  var refreshingPolicies = false;
  document.getElementById("refresh-policies").addEventListener("click", async function () {
    if (refreshingPolicies) return;
    refreshingPolicies = true;
    this.disabled = true;
    try {
      await refreshPolicies();
    } finally {
      refreshingPolicies = false;
      this.disabled = false;
    }
  });
  var refreshing = false;
  document.getElementById("refresh-claims").addEventListener("click", async function () {
    if (refreshing) return;
    refreshing = true;
    this.disabled = true;
    try {
      await refreshClaims();
    } finally {
      refreshing = false;
      this.disabled = false;
    }
  });
  backdrop.addEventListener("click", function (event) {
    if (event.target === backdrop && !holdOpen) closeDialog();
  });

  loadCsrf().finally(function () {
    if (token) showDesk();
  });
})();
