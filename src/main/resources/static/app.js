"use strict";

const keycloakUrl = "http://localhost:8180";
const realm = "pricing";
const clientId = "pricing-client";
const redirectUri = window.location.origin + "/index.html";

const oidcUrl =
    `${keycloakUrl}/realms/${realm}/protocol/openid-connect`;

let accessToken = null;
let idToken = null;
let currentUser = null;
let roles = [];

let selectedRequest = null;
let selectedRevision = null;
let pendingCreation = null;

let requestViewVersion = 0;

const assessmentVersions = {
    create: 0,
    revise: 0,
    review: 0
};

const $ = id => document.getElementById(id);


// Authentication

function base64Url(bytes) {

    return btoa(String.fromCharCode(...bytes))
        .replace(/\+/g, "-")
        .replace(/\//g, "_")
        .replace(/=+$/, "");
}

function randomValue() {

    return base64Url(
        crypto.getRandomValues(new Uint8Array(32))
    );
}

async function login() {

    const verifier = randomValue();
    const state = randomValue();

    const digest = await crypto.subtle.digest(
        "SHA-256",
        new TextEncoder().encode(verifier)
    );

    const challenge = base64Url(new Uint8Array(digest));

    sessionStorage.setItem("pkce_verifier", verifier);
    sessionStorage.setItem("oauth_state", state);

    const params = new URLSearchParams({
        client_id: clientId,
        redirect_uri: redirectUri,
        response_type: "code",
        scope: "openid",
        code_challenge: challenge,
        code_challenge_method: "S256",
        state: state
    });

    window.location.href = `${oidcUrl}/auth?${params}`;
}

async function completeLogin() {

    const params = new URLSearchParams(window.location.search);

    if (params.has("error")) {
        throw new Error("Sign-in was unsuccessful.");
    }

    const code = params.get("code");

    if (!code) {
        return false;
    }

    const verifier = sessionStorage.getItem("pkce_verifier");
    const expectedState = sessionStorage.getItem("oauth_state");

    sessionStorage.removeItem("pkce_verifier");
    sessionStorage.removeItem("oauth_state");

    window.history.replaceState({}, "", redirectUri);

    if (!verifier || !expectedState ||
        params.get("state") !== expectedState) {

        throw new Error("Invalid authentication response.");
    }

    const response = await fetch(`${oidcUrl}/token`, {

        method: "POST",

        headers: {
            "Content-Type": "application/x-www-form-urlencoded"
        },

        body: new URLSearchParams({
            grant_type: "authorization_code",
            client_id: clientId,
            redirect_uri: redirectUri,
            code: code,
            code_verifier: verifier
        })
    });

    if (!response.ok) {
        throw new Error("Could not complete sign-in.");
    }

    const tokens = await response.json();

    accessToken = tokens.access_token;
    idToken = tokens.id_token;

    const claims = decodeToken(accessToken);

    currentUser = claims.preferred_username;
    roles = claims.realm_access?.roles ?? [];

    return true;
}

function decodeToken(token) {

    let payload = token.split(".")[1]
        .replace(/-/g, "+")
        .replace(/_/g, "/");

    payload = payload.padEnd(
        Math.ceil(payload.length / 4) * 4, "="
    );

    const bytes = Uint8Array.from(
        atob(payload),
        character => character.charCodeAt(0)
    );

    return JSON.parse(new TextDecoder().decode(bytes));
}

function hasRole(role) {

    return roles.includes(role);
}

function logout() {

    const params = new URLSearchParams({
        client_id: clientId,
        post_logout_redirect_uri: redirectUri
    });

    if (idToken) {
        params.set("id_token_hint", idToken);
    }

    accessToken = null;
    idToken = null;
    currentUser = null;
    roles = [];

    window.location.href = `${oidcUrl}/logout?${params}`;
}


// API client

async function api(path, options = {}) {

    if (!accessToken) {
        throw new Error("Please sign in first.");
    }

    const headers = {
        ...options.headers,
        Authorization: `Bearer ${accessToken}`
    };

    if (options.body) {
        headers["Content-Type"] = "application/json";
    }

    const response = await fetch(path, {
        ...options,
        headers
    });

    if (response.status === 401) {

        accessToken = null;
        idToken = null;
        currentUser = null;
        roles = [];

        selectedRequest = null;
        selectedRevision = null;

        requestViewVersion++;

        clearAssessment("create");
        clearAssessment("revise");
        clearAssessment("review");

        $("dashboard").hidden = true;
        $("login-section").hidden = false;
        $("logout-button").hidden = true;
        $("username").textContent = "";
        $("user-role").textContent = "";

        throw new Error(
            "Your session has expired. Please sign in again."
        );
    }

    if (response.status === 403) {

        throw new Error(
            "You are not authorised to perform this action."
        );
    }

    if (response.status === 409) {

        throw new Error(
            "The request has changed or this action is no longer allowed. " +
            "Please refresh and try again."
        );
    }

    if (response.status === 503 &&
        path === "/pricing-assessments") {

        throw new Error(
            "The AI assistant is disabled or currently unavailable."
        );
    }

    if (!response.ok) {

        const error = await response.json().catch(() => ({}));

        throw new Error(
            error.message ||
            error.detail ||
            `Request failed (${response.status}).`
        );
    }

    if (response.status === 204) {
        return null;
    }

    return response.json();
}


// UI helpers

function showMessage(message, type = "success") {

    const element = $("message");

    element.textContent = message;
    element.className = type;
    element.hidden = false;
}

function clearMessage() {

    $("message").hidden = true;
    $("message").textContent = "";
}

async function runAction(action) {

    clearMessage();

    try {

        await action();

    } catch (error) {

        showMessage(error.message, "error");
    }
}

function addCell(row, value) {

    const cell = row.insertCell();

    cell.textContent = value ?? "—";

    return cell;
}

function statusLabel(status) {

    const element = document.createElement("span");

    element.className = `status ${status.toLowerCase()}`;
    element.textContent = status;

    return element;
}

function createButton(label, action, className = "") {

    const button = document.createElement("button");

    button.type = "button";
    button.textContent = label;
    button.className = className;

    button.addEventListener("click", async () => {

        button.disabled = true;

        try {

            await runAction(action);

        } finally {

            button.disabled = false;
        }
    });

    return button;
}

function formatDate(value) {

    return value
        ? new Date(value).toLocaleString()
        : "—";
}


// Mortgage applications

async function loadApplications() {

    const applications = await api("/mortgage-applications");

    const select = $("mortgage-application");

    select.replaceChildren(
        new Option("Select application", "")
    );

    applications
        .filter(application =>
            application.managerUsername === currentUser)
        .forEach(application => {

            const label =
                `${application.id} - ${application.applicantName}`;

            select.add(new Option(label, application.id));
        });
}


// Pricing exception dashboard

async function loadRequests() {

    const requests = await api("/pricing-exceptions");

    updateStatistics(requests);
    renderRequests(requests);
}

function updateStatistics(requests) {

    $("total-count").textContent = requests.length;

    for (const status of [
        "DRAFT",
        "PENDING",
        "APPROVED",
        "DECLINED"
    ]) {

        $(status.toLowerCase() + "-count").textContent =
            requests.filter(request =>
                request.status === status).length;
    }
}

function renderRequests(requests) {

    const table = $("requests-table");

    table.replaceChildren();

    if (requests.length === 0) {

        const cell = addCell(
            table.insertRow(),
            "No requests found."
        );

        cell.colSpan = 5;

        return;
    }

    for (const request of requests) {

        const row = table.insertRow();

        addCell(row, request.mortgageApplicationId);
        addCell(row, request.requestedBy);
        addCell(row, request.currentRevision);

        row.insertCell().append(
            statusLabel(request.status)
        );

        row.insertCell().append(
            createButton("View", () =>
                openRequest(request.id))
        );
    }
}


// Request details and revision history

async function openRequest(id) {

    const viewVersion = ++requestViewVersion;

    clearAssessment("review");
    clearAssessment("revise");

    selectedRequest = null;
    selectedRevision = null;

    $("details-section").hidden = true;
    $("revise-form").hidden = true;

    const [request, revisions] = await Promise.all([
        api(`/pricing-exceptions/${id}`),
        api(`/pricing-exceptions/${id}/revisions`)
    ]);

    if (viewVersion !== requestViewVersion) {
        return;
    }

    selectedRequest = request;

    selectedRevision = revisions.find(
        revision =>
            revision.revisionNumber === request.currentRevision
    ) ?? null;

    $("review-ai-button").parentElement.hidden =
        !hasRole("REVIEWER") || !selectedRevision;

    $("details-section").hidden = false;

    renderDetails(request, revisions);
    renderHistory(revisions);
    renderActions(request);

    $("details-section").scrollIntoView({
        block: "nearest"
    });
}

function renderDetails(request, revisions) {

    const container = $("request-details");

    container.replaceChildren();

    const currentRevision = revisions.find(
        revision =>
            revision.revisionNumber === request.currentRevision
    );

    const fields = {

        "Request ID": request.id,
        "Mortgage application": request.mortgageApplicationId,
        "Requested by": request.requestedBy,
        "Status": request.status,
        "Current revision": request.currentRevision,
        "Discount (bps)": currentRevision?.discountBps,
        "Reason": currentRevision?.reason,
        "Reviewed by": request.reviewedBy,
        "Reviewed at": formatDate(request.reviewedAt)
    };

    for (const [label, value] of Object.entries(fields)) {

        const line = document.createElement("div");
        const heading = document.createElement("strong");

        heading.textContent = `${label}: `;

        line.append(
            heading,
            String(value ?? "—")
        );

        container.append(line);
    }
}

function renderHistory(revisions) {

    const table = $("history-table");

    table.replaceChildren();

    for (const revision of revisions) {

        const row = table.insertRow();

        addCell(row, revision.revisionNumber);
        addCell(row, revision.discountBps);
        addCell(row, revision.reason);
        addCell(row, revision.createdBy);
        addCell(row, formatDate(revision.createdAt));
        addCell(row, revision.decisionStatus);
        addCell(row, revision.reviewedBy);
        addCell(row, formatDate(revision.reviewedAt));
    }
}


// Workflow actions

function renderActions(request) {

    const container = $("request-actions");

    container.replaceChildren();

    const isOwner = request.requestedBy === currentUser;

    if (hasRole("MANAGER") && isOwner) {

        if (request.status === "DRAFT") {

            container.append(
                createButton(
                    "Submit",
                    () => changeStatus(request, "submit"),
                    "primary"
                )
            );
        }

        if (request.status === "DECLINED") {

            container.append(
                createButton("Revise", () => {

                    $("revise-form").reset();
                    $("revise-form").hidden = false;
                })
            );
        }
    }

    if (hasRole("REVIEWER") &&
        !isOwner &&
        request.status === "PENDING") {

        container.append(

            createButton(
                "Approve",
                () => changeStatus(request, "approve"),
                "approve"
            ),

            createButton(
                "Decline",
                () => changeStatus(request, "decline"),
                "decline"
            )
        );
    }
}

async function changeStatus(request, action) {

    if (!window.confirm(`Confirm ${action}?`)) {
        return;
    }

    let path =
        `/pricing-exceptions/${request.id}/${action}`;

    if (action === "approve" || action === "decline") {

        path += `?expectedRevision=${request.currentRevision}`;
    }

    const updated = await api(path, {
        method: "POST"
    });

    await loadRequests();
    await openRequest(updated.id);

    showMessage(`Request status: ${updated.status}`);
}

async function createRequest() {

    const input = {

        mortgageApplicationId: $("mortgage-application").value,
        discountBps: Number($("discount").value),
        reason: $("reason").value.trim()
    };

    if (!input.reason) {

        throw new Error("Please enter a reason.");
    }

    const body = JSON.stringify(input);

    if (!pendingCreation || pendingCreation.body !== body) {

        pendingCreation = {

            body,
            key: crypto.randomUUID()
        };
    }

    const request = await api("/pricing-exceptions", {

        method: "POST",

        headers: {
            "Idempotency-Key": pendingCreation.key
        },

        body
    });

    pendingCreation = null;

    $("create-form").reset();

    await loadRequests();
    await openRequest(request.id);

    showMessage("Pricing exception created.");
}

async function reviseRequest() {

    if (!selectedRequest) {
        return;
    }

    const input = {

        discountBps: Number($("revise-discount").value),
        reason: $("revise-reason").value.trim()
    };

    if (!input.reason) {

        throw new Error("Please enter a reason.");
    }

    const request = await api(
        `/pricing-exceptions/${selectedRequest.id}/revise`,
        {
            method: "POST",
            body: JSON.stringify(input)
        }
    );

    $("revise-form").reset();
    $("revise-form").hidden = true;

    await loadRequests();
    await openRequest(request.id);

    showMessage("New revision created.");
}


// AI pricing assessment

function clearAssessment(type) {

    assessmentVersions[type]++;

    $(`${type}-ai-panel`).hidden = true;
    $(`${type}-ai-result`).textContent = "";

    if (type === "review") {

        $("review-ai-revision").textContent = "";
    }
}

async function runAssessment(type, discountBps, reason) {

    clearMessage();

    if (!Number.isInteger(discountBps) ||
        discountBps < 1 ||
        discountBps > 100) {

        showMessage(
            "Discount must be between 1 and 100 bps.",
            "error"
        );

        return;
    }

    if (!reason ||
        !reason.trim() ||
        reason.length > 4000) {

        showMessage(
            "Please enter a valid business justification.",
            "error"
        );

        return;
    }

    const version = ++assessmentVersions[type];

    const button = $(`${type}-ai-button`);
    const panel = $(`${type}-ai-panel`);
    const result = $(`${type}-ai-result`);

    const originalLabel = button.textContent;

    button.disabled = true;
    button.textContent = "Analysing...";

    panel.hidden = false;

    result.textContent =
        "Analysing request against pricing policies. Please wait...";

    try {

        const response = await api("/pricing-assessments", {

            method: "POST",

            body: JSON.stringify({
                discountBps,
                reason
            })
        });

        if (version !== assessmentVersions[type]) {
            return;
        }

        if (response.advisoryOnly !== true ||
            typeof response.assessment !== "string" ||
            response.discountBps !== discountBps) {

            throw new Error(
                "Invalid AI assessment response."
            );
        }

        result.textContent = response.assessment;

    } catch (error) {

        if (version !== assessmentVersions[type]) {
            return;
        }

        result.textContent =
            "AI assessment unavailable: " +
            error.message +
            "\n\nYou may continue with the manual workflow.";

    } finally {

        button.disabled = false;
        button.textContent = originalLabel;
    }
}

function registerAiEvents() {

    // Manager: assess a new request.

    $("create-ai-button").addEventListener(
        "click", () => runAssessment(
            "create",
            Number($("discount").value),
            $("reason").value.trim()
        )
    );

    // Manager: assess a revised request.

    $("revise-ai-button").addEventListener(
        "click", () => runAssessment(
            "revise",
            Number($("revise-discount").value),
            $("revise-reason").value.trim()
        )
    );

    // Reviewer: assess the displayed revision.

    $("review-ai-button").addEventListener(
        "click", () => {

            if (!hasRole("REVIEWER") ||
                !selectedRequest ||
                !selectedRevision) {

                showMessage(
                    "No request revision selected.",
                    "error"
                );

                return;
            }

            $("review-ai-revision").textContent =
                "Request: " + selectedRequest.id +
                " | Revision: " +
                selectedRevision.revisionNumber;

            runAssessment(
                "review",
                selectedRevision.discountBps,
                selectedRevision.reason
            );
        }
    );

    // Invalidate assessments when input changes.

    for (const id of ["discount", "reason"]) {

        $(id).addEventListener(
            "input",
            () => clearAssessment("create")
        );
    }

    $("mortgage-application").addEventListener(
        "change",
        () => clearAssessment("create")
    );

    for (const id of [
        "revise-discount",
        "revise-reason"
    ]) {

        $(id).addEventListener(
            "input",
            () => clearAssessment("revise")
        );
    }

    $("create-form").addEventListener(
        "reset",
        () => clearAssessment("create")
    );

    $("revise-form").addEventListener(
        "reset",
        () => clearAssessment("revise")
    );
}


// Event registration

function bindForm(id, action) {

    const form = $(id);

    form.addEventListener("submit", async event => {

        event.preventDefault();

        const button = form.querySelector(
            'button[type="submit"]'
        );

        button.disabled = true;

        try {

            await runAction(action);

        } finally {

            button.disabled = false;
        }
    });
}

function registerEvents() {

    $("login-button").addEventListener(
        "click",
        () => runAction(login)
    );

    $("logout-button").addEventListener(
        "click",
        logout
    );

    $("refresh-button").addEventListener(
        "click", () => runAction(async () => {

            await loadRequests();

            if (selectedRequest) {

                await openRequest(selectedRequest.id);
            }
        })
    );

    $("close-details").addEventListener("click", () => {

        requestViewVersion++;

        selectedRequest = null;
        selectedRevision = null;

        clearAssessment("review");
        clearAssessment("revise");

        $("details-section").hidden = true;
        $("revise-form").hidden = true;
    });

    bindForm("create-form", createRequest);
    bindForm("revise-form", reviseRequest);
}


// Application initialisation

async function initialise() {

    registerEvents();
    registerAiEvents();

    const authenticated = await completeLogin();

    if (!authenticated) {
        return;
    }

    $("username").textContent = currentUser;

    $("user-role").textContent = roles
        .filter(role =>
            role === "MANAGER" || role === "REVIEWER")
        .join(", ");

    $("login-section").hidden = true;
    $("logout-button").hidden = false;
    $("dashboard").hidden = false;

    $("create-section").hidden = !hasRole("MANAGER");

    if (hasRole("MANAGER")) {

        await loadApplications();
    }

    await loadRequests();
}

runAction(initialise);