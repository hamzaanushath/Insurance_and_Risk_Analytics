(function () {
  var tokenKey = "shield.token";
  var nameKey = "shield.name";
  var token = sessionStorage.getItem(tokenKey) || "";
  var csrfHeader = "X-XSRF-TOKEN";
  var csrfToken = "";
  var hotPolicy = "";
  var hotClaim = "";
  var knownStatus = {};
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
    if (poll) clearInterval(poll);
    poll = setInterval(function () { refreshClaims(true); }, 2000);
  }

  function showLogin() {
    if (poll) clearInterval(poll);
    token = "";
    sessionStorage.removeItem(tokenKey);
    sessionStorage.removeItem(nameKey);
    desk.hidden = true;
    login.hidden = false;
    closeDialog();
  }

  async function loadCsrf() {
    var response = await fetch("/api/csrf");
    if (!response.ok) return;
    var body = await response.json();
    csrfHeader = body.headerName || csrfHeader;
    csrfToken = body.token || "";
  }

  async function api(path, options) {
    var opts = options || {};
    var headers = Object.assign({}, opts.headers || {});
    if (csrfToken) headers[csrfHeader] = csrfToken;
    if (token) headers.Authorization = "Bearer " + token;
    var response = await fetch(path, {
      method: opts.method || "GET",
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
      return body.message || "The request was not accepted.";
    } catch (ex) {
      return "The request was not accepted.";
    }
  }

  function closeDialog() { backdrop.hidden = true; }

  function openDialog(title, node) {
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
      go.addEventListener("click", onPrimary);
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
      button.className = "row" + (policy.policyNumber === hotPolicy ? " row-hot" : "");
      button.innerHTML = "";
      var number = document.createElement("span");
      number.className = "id";
      number.textContent = policy.policyNumber;
      var name = document.createElement("span");
      name.textContent = policy.holderName;
      var status = document.createElement("span");
      status.textContent = policy.status;
      button.append(number, name, status);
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
      var button = document.createElement("button");
      button.type = "button";
      button.className = "row" + (claim.claimId === hotClaim ? " row-hot" : "");
      var number = document.createElement("span");
      number.className = "id";
      number.textContent = claim.policyNumber;
      var status = document.createElement("span");
      status.textContent = claim.status;
      var severity = document.createElement("span");
      severity.className = "muted";
      severity.textContent = claim.severity || "—";
      button.append(number, status, severity);
      button.addEventListener("click", function () { showClaim(claim); });
      item.append(button);
      claimList.append(item);
    });
  }

  function showPolicy(policy) {
    var wrap = document.createElement("div");
    wrap.append(details([
      ["Number", policy.policyNumber],
      ["Holder", policy.holderName],
      ["Vehicle", policy.vehicleRegistration],
      ["Status", policy.status],
      ["Cover", money(policy.coverLimit)],
      ["Deductible", money(policy.deductible)]
    ]));
    wrap.append(actions());
    openDialog(policy.holderName, wrap);
  }

  function showClaim(claim) {
    var wrap = document.createElement("div");
    wrap.dataset.claimId = claim.claimId;
    wrap.append(details([
      ["Claim", claim.claimId],
      ["Policy", claim.policyNumber],
      ["Status", claim.status],
      ["Severity", claim.severity],
      ["Cost band", claim.costBand],
      ["Photo", claim.status === "NOTIFIED" ? "Link ready for 15 minutes" : "Waiting for assessment"]
    ]));
    if (claim.imageUrl) {
      var link = document.createElement("p");
      link.className = "sub";
      var anchor = document.createElement("a");
      anchor.href = claim.imageUrl;
      anchor.textContent = "Open photo";
      anchor.target = "_blank";
      anchor.rel = "noopener";
      link.append(anchor);
      wrap.append(link);
    }
    wrap.append(actions());
    openDialog("Claim " + claim.policyNumber, wrap);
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
    if (!backdrop.hidden && dialogBody.firstChild && dialogBody.firstChild.dataset.claimId === hotClaim) {
      var open = claims.find(function (claim) { return claim.claimId === hotClaim; });
      if (open) showClaim(open);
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
          coverLimit: cover.input.value.trim(),
          deductible: deductible.input.value.trim()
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
    openDialog("Add policy holder", wrap);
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
    openDialog("Submit a claim", wrap);
  }

  document.getElementById("login-form").addEventListener("submit", async function (event) {
    event.preventDefault();
    var error = document.getElementById("login-error");
    error.hidden = true;
    await loadCsrf();
    var headers = { "Content-Type": "application/json" };
    headers[csrfHeader] = csrfToken;
    var response = await fetch("/api/login", {
      method: "POST",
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
  });

  document.getElementById("sign-out").addEventListener("click", showLogin);
  document.getElementById("add-policy").addEventListener("click", addPolicy);
  document.getElementById("add-claim").addEventListener("click", addClaim);
  backdrop.addEventListener("click", function (event) {
    if (event.target === backdrop) closeDialog();
  });

  loadCsrf().finally(function () {
    if (token) showDesk();
  });
})();
