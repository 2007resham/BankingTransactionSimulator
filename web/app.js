(function () {
    "use strict";

    var state = {
        accounts: [],
        totalMoney: 0,
        lastConcurrencyRaw: "",
        lastConcurrencyFilter: "ALL",
        lastStatementText: "",
        lastStatementAccNo: ""
    };

    var elements = {
        connectionBadge: document.getElementById("connectionBadge"),
        connectionText: document.getElementById("connectionText"),
        backendWarning: document.getElementById("backendWarning"),
        kpiTotalMoney: document.getElementById("kpiTotalMoney"),
        kpiTotalAccounts: document.getElementById("kpiTotalAccounts"),
        kpiLastResult: document.getElementById("kpiLastResult"),
        accountsTableBody: document.getElementById("accountsTableBody"),
        accountsFooterSummary: document.getElementById("accountsFooterSummary"),
        accountSearch: document.getElementById("accountSearch"),
        operationFeedback: document.getElementById("operationFeedback"),
        lockOrderPreview: document.getElementById("lockOrderPreview"),
        consoleMirrorOutput: document.getElementById("consoleMirrorOutput")
    };

    document.addEventListener("DOMContentLoaded", function () {
        setupNavigationTabs();
        setupOperationTabs();
        setupForms();
        setupAccountControls();
        setupStatementControls();
        setupDemoControls();
        setupConsoleMirror();

        appendConsoleMirror([
            "========================================================================",
            "                        JAVA NATIONAL BANK                              ",
            "                  Banking Transaction Simulator                         ",
            "  Team: Resham Singh | Sheikh Aminul Sabeer | Daksh Perswal | Ramandeep ",
            "========================================================================"
        ]);

        refreshAccounts();
    });

    function setupNavigationTabs() {
        var navTabs = document.querySelectorAll(".nav-tab");
        for (var i = 0; i < navTabs.length; i++) {
            navTabs[i].addEventListener("click", function () {
                switchMainTab(this.getAttribute("data-tab"));
            });
        }
    }

    function switchMainTab(tabName) {
        var navTabs = document.querySelectorAll(".nav-tab");
        var panels = document.querySelectorAll(".tab-panel");
        for (var i = 0; i < navTabs.length; i++) {
            var isTarget = navTabs[i].getAttribute("data-tab") === tabName;
            navTabs[i].classList.toggle("active", isTarget);
        }
        for (var j = 0; j < panels.length; j++) {
            var panelTarget = panels[j].id === "tab-" + tabName;
            panels[j].classList.toggle("active", panelTarget);
        }
    }

    function setupOperationTabs() {
        var opTabs = document.querySelectorAll(".op-tab");
        for (var i = 0; i < opTabs.length; i++) {
            opTabs[i].addEventListener("click", function () {
                switchOperationTab(this.getAttribute("data-op"));
            });
        }
    }

    function switchOperationTab(opName) {
        var opTabs = document.querySelectorAll(".op-tab");
        var opForms = document.querySelectorAll(".op-form");
        for (var i = 0; i < opTabs.length; i++) {
            opTabs[i].classList.toggle("active", opTabs[i].getAttribute("data-op") === opName);
        }
        for (var j = 0; j < opForms.length; j++) {
            opForms[j].classList.toggle("active", opForms[j].getAttribute("data-op-panel") === opName);
        }
    }

    function setupForms() {
        document.getElementById("formCreate").addEventListener("submit", handleCreateAccount);
        document.getElementById("formDeposit").addEventListener("submit", handleDeposit);
        document.getElementById("formWithdraw").addEventListener("submit", handleWithdraw);
        document.getElementById("formTransfer").addEventListener("submit", handleTransfer);

        bindSelectToInput("depositQuickSelect", "depositAccNo");
        bindSelectToInput("withdrawQuickSelect", "withdrawAccNo");
        bindSelectToInput("transferFromSelect", "transferFromAccNo", updateLockOrderPreview);
        bindSelectToInput("transferToSelect", "transferToAccNo", updateLockOrderPreview);
        bindSelectToInput("statementQuickSelect", "statementAccNo");

        document.getElementById("transferFromAccNo").addEventListener("input", updateLockOrderPreview);
        document.getElementById("transferToAccNo").addEventListener("input", updateLockOrderPreview);
    }

    function bindSelectToInput(selectId, inputId, callback) {
        var selectEl = document.getElementById(selectId);
        var inputEl = document.getElementById(inputId);
        selectEl.addEventListener("change", function () {
            if (selectEl.value) {
                inputEl.value = selectEl.value;
            }
            if (typeof callback === "function") {
                callback();
            }
        });
    }

    function setupAccountControls() {
        document.getElementById("btnRefreshAccounts").addEventListener("click", function () {
            refreshAccounts();
        });
        elements.accountSearch.addEventListener("input", renderAccountsTable);
    }

    function setupStatementControls() {
        document.getElementById("btnLoadStatement").addEventListener("click", loadStatement);
        document.getElementById("statementAccNo").addEventListener("keydown", function (event) {
            if (event.key === "Enter") {
                event.preventDefault();
                loadStatement();
            }
        });

        document.getElementById("btnCopyStatement").addEventListener("click", function () {
            if (!state.lastStatementText) {
                return;
            }
            if (navigator.clipboard && navigator.clipboard.writeText) {
                navigator.clipboard.writeText(state.lastStatementText);
            }
        });

        document.getElementById("btnDownloadStatement").addEventListener("click", function () {
            if (!state.lastStatementText) {
                return;
            }
            var blob = new Blob([state.lastStatementText], { type: "text/plain;charset=utf-8" });
            var url = URL.createObjectURL(blob);
            var link = document.createElement("a");
            link.href = url;
            link.download = (state.lastStatementAccNo || "statement") + "-statement.txt";
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);
            URL.revokeObjectURL(url);
        });
    }

    function setupDemoControls() {
        document.getElementById("btnRunConcurrency").addEventListener("click", runConcurrencyDemo);
        document.getElementById("btnRunRace").addEventListener("click", runRaceConditionDemo);

        var filterBtns = document.querySelectorAll("#concurrencyLogFilters .pill-btn");
        for (var i = 0; i < filterBtns.length; i++) {
            filterBtns[i].addEventListener("click", function () {
                for (var j = 0; j < filterBtns.length; j++) {
                    filterBtns[j].classList.remove("active");
                }
                this.classList.add("active");
                state.lastConcurrencyFilter = this.getAttribute("data-filter");
                renderConcurrencyLogs();
            });
        }
    }

    function setupConsoleMirror() {
        document.getElementById("btnClearMirror").addEventListener("click", function () {
            elements.consoleMirrorOutput.textContent = "";
        });
        document.getElementById("btnToggleMirror").addEventListener("click", function () {
            var isHidden = elements.consoleMirrorOutput.classList.toggle("hidden");
            this.textContent = isHidden ? "Expand" : "Collapse";
        });
    }

    /* ---------------- API Helpers ---------------- */

    function apiGet(path) {
        return fetch(path, { method: "GET", cache: "no-store" })
            .then(function (response) {
                markBackendOnline();
                return response.json();
            })
            .catch(function (err) {
                markBackendOffline();
                throw err;
            });
    }

    function apiPost(path, paramsObj) {
        var body = new URLSearchParams(paramsObj);
        return fetch(path, {
            method: "POST",
            headers: { "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8" },
            body: body.toString()
        })
            .then(function (response) {
                markBackendOnline();
                return response.json();
            })
            .catch(function (err) {
                markBackendOffline();
                throw err;
            });
    }

    function markBackendOnline() {
        elements.connectionBadge.className = "status-pill status-online";
        elements.connectionText.textContent = "Connected to Java 17 WebServer";
        elements.backendWarning.classList.add("hidden");
    }

    function markBackendOffline() {
        elements.connectionBadge.className = "status-pill status-offline";
        elements.connectionText.textContent = "Java Backend Disconnected";
        elements.backendWarning.classList.remove("hidden");
    }

    /* ---------------- Accounts & KPIs ---------------- */

    function refreshAccounts() {
        return apiGet("/api/accounts")
            .then(function (data) {
                if (!data.ok) {
                    return;
                }
                state.accounts = data.accounts || [];
                state.totalMoney = Number(data.totalMoney || 0);
                elements.kpiTotalMoney.textContent = formatRs(state.totalMoney);
                elements.kpiTotalAccounts.textContent = String(data.totalAccounts || 0);
                elements.accountsFooterSummary.textContent =
                    "Total Money: " + formatRs(state.totalMoney) + " | Total Accounts: " + (data.totalAccounts || 0);

                populateAccountDropdowns();
                renderAccountsTable();
            })
            .catch(function () {
                // Handled by markBackendOffline
            });
    }

    function populateAccountDropdowns() {
        var dropdowns = document.querySelectorAll(".account-dropdown");
        for (var i = 0; i < dropdowns.length; i++) {
            var select = dropdowns[i];
            var previousValue = select.value;
            while (select.options.length > 1) {
                select.remove(1);
            }
            for (var j = 0; j < state.accounts.length; j++) {
                var acc = state.accounts[j];
                var option = document.createElement("option");
                option.value = acc.accountNumber;
                option.textContent = acc.accountNumber + " - " + acc.holderName + " (" + formatRs(acc.balance) + ")";
                select.appendChild(option);
            }
            if (previousValue) {
                select.value = previousValue;
            }
        }
    }

    function renderAccountsTable() {
        var query = (elements.accountSearch.value || "").trim().toLowerCase();
        var filtered = [];
        for (var i = 0; i < state.accounts.length; i++) {
            var acc = state.accounts[i];
            if (!query ||
                acc.accountNumber.toLowerCase().indexOf(query) !== -1 ||
                acc.holderName.toLowerCase().indexOf(query) !== -1) {
                filtered.push(acc);
            }
        }

        var tbody = elements.accountsTableBody;
        tbody.innerHTML = "";

        if (filtered.length === 0) {
            var emptyRow = document.createElement("tr");
            var emptyCell = document.createElement("td");
            emptyCell.colSpan = 5;
            emptyCell.className = "empty-cell";
            emptyCell.textContent = state.accounts.length === 0
                ? "No accounts found in the bank. Create one using Option 1."
                : "No accounts match your filter.";
            emptyRow.appendChild(emptyCell);
            tbody.appendChild(emptyRow);
            return;
        }

        for (var k = 0; k < filtered.length; k++) {
            var item = filtered[k];
            var tr = document.createElement("tr");

            var tdAcc = document.createElement("td");
            tdAcc.className = "mono";
            tdAcc.textContent = item.accountNumber;

            var tdHolder = document.createElement("td");
            tdHolder.textContent = item.holderName;

            var tdBal = document.createElement("td");
            tdBal.className = "num-col mono";
            tdBal.textContent = formatRs(item.balance);

            var tdTxns = document.createElement("td");
            tdTxns.className = "num-col mono";
            tdTxns.textContent = String(item.transactionCount);

            var tdActions = document.createElement("td");
            var wrap = document.createElement("div");
            wrap.className = "quick-actions";

            wrap.appendChild(createActionChip("Deposit", item.accountNumber, function (accNo) {
                switchOperationTab("deposit");
                document.getElementById("depositQuickSelect").value = accNo;
                document.getElementById("depositAccNo").value = accNo;
                document.getElementById("depositAmount").focus();
            }));

            wrap.appendChild(createActionChip("Withdraw", item.accountNumber, function (accNo) {
                switchOperationTab("withdraw");
                document.getElementById("withdrawQuickSelect").value = accNo;
                document.getElementById("withdrawAccNo").value = accNo;
                document.getElementById("withdrawAmount").focus();
            }));

            wrap.appendChild(createActionChip("Transfer", item.accountNumber, function (accNo) {
                switchOperationTab("transfer");
                document.getElementById("transferFromSelect").value = accNo;
                document.getElementById("transferFromAccNo").value = accNo;
                updateLockOrderPreview();
                document.getElementById("transferAmount").focus();
            }));

            wrap.appendChild(createActionChip("Statement", item.accountNumber, function (accNo) {
                switchMainTab("statement");
                document.getElementById("statementQuickSelect").value = accNo;
                document.getElementById("statementAccNo").value = accNo;
                loadStatement();
            }));

            tdActions.appendChild(wrap);
            tr.appendChild(tdAcc);
            tr.appendChild(tdHolder);
            tr.appendChild(tdBal);
            tr.appendChild(tdTxns);
            tr.appendChild(tdActions);
            tbody.appendChild(tr);
        }
    }

    function createActionChip(label, accNo, handler) {
        var btn = document.createElement("button");
        btn.type = "button";
        btn.className = "action-chip";
        btn.textContent = label;
        btn.addEventListener("click", function () {
            handler(accNo);
        });
        return btn;
    }

    /* ---------------- Operations 1-4 ---------------- */

    function handleCreateAccount(event) {
        event.preventDefault();
        var holderName = document.getElementById("createHolderName").value;
        var openingBalance = document.getElementById("createOpeningBalance").value;

        apiPost("/api/accounts/create", {
            holderName: holderName,
            openingBalance: openingBalance
        }).then(function (data) {
            if (!data.ok) {
                showOperationError(data.exception, data.message, "--- CREATE ACCOUNT ---");
                return;
            }
            var acc = data.account;
            showOperationSuccess("[OK] " + data.message, [
                ["Account Number", acc.accountNumber],
                ["Holder Name", acc.holderName],
                ["Opening Balance", formatRs(acc.balance)]
            ]);
            appendConsoleMirror([
                "--- CREATE ACCOUNT ---",
                "[OK] Account created successfully!",
                "Account Number : " + acc.accountNumber,
                "Holder Name    : " + acc.holderName,
                "Opening Balance: " + formatRs(acc.balance),
                "------------------------------------------------------------------------"
            ]);
            document.getElementById("createHolderName").value = "";
            document.getElementById("createOpeningBalance").value = "";
            refreshAccounts();
        }).catch(function () {
            showOperationError("ConnectionError", "Cannot reach Java WebServer.", "--- CREATE ACCOUNT ---");
        });
    }

    function handleDeposit(event) {
        event.preventDefault();
        var accNo = document.getElementById("depositAccNo").value;
        var amount = document.getElementById("depositAmount").value;

        apiPost("/api/deposit", {
            accountNumber: accNo,
            amount: amount
        }).then(function (data) {
            if (!data.ok) {
                showOperationError(data.exception, data.message, "--- DEPOSIT ---");
                return;
            }
            showOperationSuccess("[OK] " + data.message, [
                ["Account Number", data.accountNumber],
                ["Holder Name", data.holderName],
                ["Balance BEFORE", formatRs(data.balanceBefore)],
                ["Deposited", formatRs(data.amount)],
                ["Balance AFTER", formatRs(data.balanceAfter)]
            ]);
            appendConsoleMirror([
                "--- DEPOSIT ---",
                "Holder Name   : " + data.holderName,
                "Balance BEFORE: " + formatRs(data.balanceBefore),
                "[OK] Deposit completed successfully.",
                "Balance AFTER : " + formatRs(data.balanceAfter),
                "------------------------------------------------------------------------"
            ]);
            document.getElementById("depositAmount").value = "";
            refreshAccounts();
        }).catch(function () {
            showOperationError("ConnectionError", "Cannot reach Java WebServer.", "--- DEPOSIT ---");
        });
    }

    function handleWithdraw(event) {
        event.preventDefault();
        var accNo = document.getElementById("withdrawAccNo").value;
        var amount = document.getElementById("withdrawAmount").value;

        apiPost("/api/withdraw", {
            accountNumber: accNo,
            amount: amount
        }).then(function (data) {
            if (!data.ok) {
                showOperationError(data.exception, data.message, "--- WITHDRAW ---");
                return;
            }
            showOperationSuccess("[OK] " + data.message, [
                ["Account Number", data.accountNumber],
                ["Holder Name", data.holderName],
                ["Balance BEFORE", formatRs(data.balanceBefore)],
                ["Withdrawn", formatRs(data.amount)],
                ["Balance AFTER", formatRs(data.balanceAfter)]
            ]);
            appendConsoleMirror([
                "--- WITHDRAW ---",
                "Holder Name   : " + data.holderName,
                "Balance BEFORE: " + formatRs(data.balanceBefore),
                "[OK] Withdrawal completed successfully.",
                "Balance AFTER : " + formatRs(data.balanceAfter),
                "------------------------------------------------------------------------"
            ]);
            document.getElementById("withdrawAmount").value = "";
            refreshAccounts();
        }).catch(function () {
            showOperationError("ConnectionError", "Cannot reach Java WebServer.", "--- WITHDRAW ---");
        });
    }

    function handleTransfer(event) {
        event.preventDefault();
        var fromAccNo = document.getElementById("transferFromAccNo").value;
        var toAccNo = document.getElementById("transferToAccNo").value;
        var amount = document.getElementById("transferAmount").value;

        apiPost("/api/transfer", {
            fromAccountNumber: fromAccNo,
            toAccountNumber: toAccNo,
            amount: amount
        }).then(function (data) {
            if (!data.ok) {
                showOperationError(data.exception, data.message, "--- TRANSFER ---");
                return;
            }
            showOperationSuccess("[OK] " + data.message, [
                ["Lock Order (compareTo)", data.firstLock + " -> " + data.secondLock],
                ["Transfer Amount", formatRs(data.amount)],
                ["Source (" + data.fromAccountNumber + ") BEFORE", formatRs(data.fromBefore)],
                ["Source (" + data.fromAccountNumber + ") AFTER", formatRs(data.fromAfter)],
                ["Destination (" + data.toAccountNumber + ") BEFORE", formatRs(data.toBefore)],
                ["Destination (" + data.toAccountNumber + ") AFTER", formatRs(data.toAfter)]
            ]);
            appendConsoleMirror([
                "--- TRANSFER ---",
                "Source (" + data.fromAccountNumber + ") Balance BEFORE     : " + formatRs(data.fromBefore),
                "Destination (" + data.toAccountNumber + ") Balance BEFORE: " + formatRs(data.toBefore),
                "[OK] Transfer completed successfully.",
                "Source (" + data.fromAccountNumber + ") Balance AFTER      : " + formatRs(data.fromAfter),
                "Destination (" + data.toAccountNumber + ") Balance AFTER : " + formatRs(data.toAfter),
                "------------------------------------------------------------------------"
            ]);
            document.getElementById("transferAmount").value = "";
            refreshAccounts();
        }).catch(function () {
            showOperationError("ConnectionError", "Cannot reach Java WebServer.", "--- TRANSFER ---");
        });
    }

    function updateLockOrderPreview() {
        var fromAcc = (document.getElementById("transferFromAccNo").value || "").trim();
        var toAcc = (document.getElementById("transferToAccNo").value || "").trim();

        if (!fromAcc || !toAcc) {
            elements.lockOrderPreview.innerHTML =
                "Deadlock Prevention Lock Order: Enter both account numbers to preview <code>compareTo()</code> lock order.";
            return;
        }
        if (fromAcc === toAcc) {
            elements.lockOrderPreview.textContent =
                "Same account selected (" + fromAcc + "): Bank.transfer() will throw InvalidAmountException.";
            return;
        }
        var first = fromAcc < toAcc ? fromAcc : toAcc;
        var second = fromAcc < toAcc ? toAcc : fromAcc;
        elements.lockOrderPreview.textContent =
            "Deadlock Prevention (compareTo): 1st Lock " + first + " -> 2nd Lock " + second + " (unlocked in reverse order)";
    }

    function showOperationSuccess(title, rows) {
        var box = elements.operationFeedback;
        box.className = "receipt-box receipt-ok";
        box.innerHTML = "";

        var heading = document.createElement("div");
        heading.className = "receipt-title";
        heading.textContent = title;
        box.appendChild(heading);

        var grid = document.createElement("div");
        grid.className = "receipt-grid";
        for (var i = 0; i < rows.length; i++) {
            var k = document.createElement("span");
            k.className = "receipt-key";
            k.textContent = rows[i][0] + ":";

            var v = document.createElement("strong");
            v.className = "mono";
            v.textContent = rows[i][1];

            grid.appendChild(k);
            grid.appendChild(v);
        }
        box.appendChild(grid);

        elements.kpiLastResult.textContent = title;
        elements.kpiLastResult.className = "kpi-status text-success";
    }

    function showOperationError(exceptionName, message, sectionTitle) {
        var box = elements.operationFeedback;
        box.className = "receipt-box receipt-err";
        box.innerHTML = "";

        var heading = document.createElement("div");
        heading.className = "receipt-title";
        heading.textContent = "[ERROR] " + exceptionName;
        box.appendChild(heading);

        var msg = document.createElement("div");
        msg.textContent = message;
        box.appendChild(msg);

        elements.kpiLastResult.textContent = "[ERROR] " + exceptionName;
        elements.kpiLastResult.className = "kpi-status text-danger";

        appendConsoleMirror([
            sectionTitle,
            "[ERROR] (" + exceptionName + ") " + message,
            "------------------------------------------------------------------------"
        ]);
    }

    /* ---------------- Option 6: Statement ---------------- */

    function loadStatement() {
        var accNo = (document.getElementById("statementAccNo").value || "").trim();
        var errBox = document.getElementById("statementError");
        var emptyBox = document.getElementById("statementEmpty");
        var contentBox = document.getElementById("statementContent");

        errBox.classList.add("hidden");

        apiGet("/api/statement?accountNumber=" + encodeURIComponent(accNo))
            .then(function (data) {
                if (!data.ok) {
                    contentBox.classList.add("hidden");
                    emptyBox.classList.add("hidden");
                    errBox.textContent = "[ERROR] (" + data.exception + ") " + data.message;
                    errBox.classList.remove("hidden");
                    appendConsoleMirror([
                        "--- ACCOUNT STATEMENT ---",
                        "[ERROR] " + data.message,
                        "------------------------------------------------------------------------"
                    ]);
                    return;
                }

                emptyBox.classList.add("hidden");
                contentBox.classList.remove("hidden");

                var acc = data.account;
                var txns = data.transactions || [];
                state.lastStatementText = data.statementText || "";
                state.lastStatementAccNo = acc.accountNumber;

                document.getElementById("stmtAccNo").textContent = acc.accountNumber;
                document.getElementById("stmtHolder").textContent = acc.holderName;
                document.getElementById("stmtOpening").textContent = formatRs(acc.openingBalance);
                document.getElementById("stmtClosing").textContent = formatRs(acc.balance);
                document.getElementById("stmtCount").textContent = String(txns.length);
                document.getElementById("statementRawText").textContent = state.lastStatementText;

                var tbody = document.getElementById("statementTableBody");
                tbody.innerHTML = "";

                if (txns.length === 0) {
                    var emptyRow = document.createElement("tr");
                    var emptyCell = document.createElement("td");
                    emptyCell.colSpan = 6;
                    emptyCell.className = "empty-cell";
                    emptyCell.textContent = "No transactions recorded yet.";
                    emptyRow.appendChild(emptyCell);
                    tbody.appendChild(emptyRow);
                } else {
                    for (var i = 0; i < txns.length; i++) {
                        var tx = txns[i];
                        var tr = document.createElement("tr");

                        var tdId = document.createElement("td");
                        tdId.className = "mono";
                        tdId.textContent = String(tx.id);

                        var tdTime = document.createElement("td");
                        tdTime.className = "mono";
                        tdTime.textContent = tx.timestamp;

                        var tdType = document.createElement("td");
                        var badge = document.createElement("span");
                        badge.className = "badge badge-" + tx.type.toLowerCase();
                        badge.textContent = tx.type;
                        tdType.appendChild(badge);

                        var tdDesc = document.createElement("td");
                        tdDesc.textContent = tx.description;

                        var tdAmt = document.createElement("td");
                        tdAmt.className = "num-col mono";
                        tdAmt.textContent = formatRs(tx.amount);

                        var tdBal = document.createElement("td");
                        tdBal.className = "num-col mono";
                        tdBal.textContent = formatRs(tx.balanceAfter);

                        tr.appendChild(tdId);
                        tr.appendChild(tdTime);
                        tr.appendChild(tdType);
                        tr.appendChild(tdDesc);
                        tr.appendChild(tdAmt);
                        tr.appendChild(tdBal);
                        tbody.appendChild(tr);
                    }
                }

                appendConsoleMirror([
                    "--- ACCOUNT STATEMENT ---",
                    "[OK] Generated statement for " + acc.accountNumber + " (" + txns.length + " transactions).",
                    "------------------------------------------------------------------------"
                ]);
            })
            .catch(function () {
                contentBox.classList.add("hidden");
                emptyBox.classList.add("hidden");
                errBox.textContent = "[ERROR] Cannot reach Java WebServer.";
                errBox.classList.remove("hidden");
            });
    }

    /* ---------------- Option 7: Concurrency Demo ---------------- */

    function runConcurrencyDemo() {
        var btn = document.getElementById("btnRunConcurrency");
        btn.disabled = true;
        btn.textContent = "Running 200 Threads...";

        apiPost("/api/demo/concurrency", {})
            .then(function (data) {
                state.lastConcurrencyRaw = data.rawOutput || "";
                renderConcurrencyResults(state.lastConcurrencyRaw);
                appendConsoleMirror([
                    "--- RUNNING MULTITHREADING DEMO (Option 7) ---",
                    "[OK] Executed ConcurrencyDemo.run() with 8 threads and 200 tasks.",
                    "------------------------------------------------------------------------"
                ]);
                elements.kpiLastResult.textContent = "[OK] Multithreading Demo Finished";
                elements.kpiLastResult.className = "kpi-status text-success";
            })
            .catch(function () {
                elements.kpiLastResult.textContent = "[ERROR] Cannot reach Java WebServer";
                elements.kpiLastResult.className = "kpi-status text-danger";
            })
            .finally(function () {
                btn.disabled = false;
                btn.textContent = "Run 200 Concurrent Tasks";
            });
    }

    function renderConcurrencyResults(raw) {
        document.getElementById("concurrencyEmpty").classList.add("hidden");
        document.getElementById("concurrencyResults").classList.remove("hidden");

        var lines = raw.split(/\r?\n/);
        var beforeMap = {};
        var afterMap = {};
        var check2Map = {};
        var section = "";

        var startTotal = "-";
        var totalDeposits = "-";
        var totalWithdraws = "-";
        var expectedTotal = "-";
        var actualTotal = "-";
        var check1 = "UNKNOWN";
        var check2 = "UNKNOWN";
        var summaryTasks = "-";

        for (var i = 0; i < lines.length; i++) {
            var line = lines[i];
            var trimmed = line.trim();

            if (trimmed === "--- BEFORE ---") {
                section = "BEFORE";
                continue;
            }
            if (trimmed.indexOf("--- DURING:") === 0) {
                section = "DURING";
                continue;
            }
            if (trimmed === "--- AFTER ---") {
                section = "AFTER";
                continue;
            }
            if (trimmed === "--- CONSISTENCY CHECK ---") {
                section = "CHECK";
                continue;
            }

            if (section === "BEFORE" || section === "AFTER") {
                var rowMatch = trimmed.match(/^(ACC\d+)\s*\|\s*([^|]+?)\s*\|\s*(Rs\.\s*[\d,.\-]+)$/);
                if (rowMatch) {
                    var target = section === "BEFORE" ? beforeMap : afterMap;
                    target[rowMatch[1]] = {
                        accNo: rowMatch[1],
                        holder: rowMatch[2].trim(),
                        balanceText: rowMatch[3].replace(/\s+/g, " ").trim(),
                        balanceNum: parseRsNumber(rowMatch[3])
                    };
                }
            } else if (section === "CHECK") {
                if (trimmed.indexOf("Starting Total") === 0) startTotal = afterColon(trimmed);
                else if (trimmed.indexOf("Total Deposits") === 0) totalDeposits = afterColon(trimmed);
                else if (trimmed.indexOf("Total Withdraws") === 0) totalWithdraws = afterColon(trimmed);
                else if (trimmed.indexOf("Expected Total") === 0) expectedTotal = afterColon(trimmed);
                else if (trimmed.indexOf("Actual Total") === 0) actualTotal = afterColon(trimmed);
                else if (trimmed.indexOf("CONSISTENCY CHECK 1:") === 0) check1 = afterColon(trimmed);
                else if (trimmed.indexOf("CONSISTENCY CHECK 2:") === 0) check2 = afterColon(trimmed);
                else if (trimmed.indexOf("Summary:") === 0) summaryTasks = trimmed.replace("Summary:", "").trim();
                else {
                    var accCheck = trimmed.match(/^Account\s+(ACC\d+):\s*(PASSED|FAILED)\s*\|\s*Txns:\s*(\d+)$/);
                    if (accCheck) {
                        check2Map[accCheck[1]] = { status: accCheck[2], txns: accCheck[3] };
                    }
                }
            }
        }

        setVerdictCard("check1Banner", "check1Status", check1);
        setVerdictCard("check2Banner", "check2Status", check2);

        document.getElementById("cdStartTotal").textContent = startTotal;
        document.getElementById("cdDeposits").textContent = totalDeposits;
        document.getElementById("cdWithdraws").textContent = totalWithdraws;
        document.getElementById("cdExpected").textContent = expectedTotal;
        document.getElementById("cdActual").textContent = actualTotal;
        document.getElementById("cdTaskCounts").textContent = summaryTasks;

        var tbody = document.getElementById("concurrencyTableBody");
        tbody.innerHTML = "";
        var keys = Object.keys(beforeMap).sort();
        for (var k = 0; k < keys.length; k++) {
            var accNo = keys[k];
            var b = beforeMap[accNo];
            var a = afterMap[accNo] || b;
            var c = check2Map[accNo] || { status: "-", txns: "-" };
            var delta = a.balanceNum - b.balanceNum;
            var deltaText = (delta >= 0 ? "+" : "-") + formatRs(Math.abs(delta));

            var tr = document.createElement("tr");

            var tdAcc = document.createElement("td");
            tdAcc.className = "mono";
            tdAcc.textContent = accNo;

            var tdHolder = document.createElement("td");
            tdHolder.textContent = b.holder;

            var tdBefore = document.createElement("td");
            tdBefore.className = "num-col mono";
            tdBefore.textContent = b.balanceText;

            var tdAfter = document.createElement("td");
            tdAfter.className = "num-col mono";
            tdAfter.textContent = a.balanceText;

            var tdDelta = document.createElement("td");
            tdDelta.className = "num-col mono " + (delta >= 0 ? "text-success" : "text-danger");
            tdDelta.textContent = deltaText;

            var tdTxns = document.createElement("td");
            tdTxns.className = "num-col mono";
            tdTxns.textContent = c.txns;

            var tdCheck = document.createElement("td");
            var badge = document.createElement("span");
            badge.className = "badge " + (c.status === "PASSED" ? "badge-passed" : "badge-failed");
            badge.textContent = c.status;
            tdCheck.appendChild(badge);

            tr.appendChild(tdAcc);
            tr.appendChild(tdHolder);
            tr.appendChild(tdBefore);
            tr.appendChild(tdAfter);
            tr.appendChild(tdDelta);
            tr.appendChild(tdTxns);
            tr.appendChild(tdCheck);
            tbody.appendChild(tr);
        }

        renderConcurrencyLogs();
    }

    function renderConcurrencyLogs() {
        var raw = state.lastConcurrencyRaw;
        var filter = state.lastConcurrencyFilter;
        var outEl = document.getElementById("concurrencyLogOutput");

        if (filter === "RAW") {
            outEl.textContent = raw;
            return;
        }

        var lines = raw.split(/\r?\n/);
        var duringLines = [];
        var inDuring = false;

        for (var i = 0; i < lines.length; i++) {
            var line = lines[i];
            if (line.indexOf("--- DURING:") !== -1) {
                inDuring = true;
                continue;
            }
            if (line.trim() === "--- AFTER ---") {
                break;
            }
            if (inDuring && line.trim().length > 0) {
                if (filter === "ALL" || line.indexOf(filter) !== -1) {
                    duringLines.push(line);
                }
            }
        }

        outEl.textContent = duringLines.length > 0
            ? duringLines.join("\n")
            : "No log lines match filter: " + filter;
    }

    function setVerdictCard(cardId, statusId, resultText) {
        var card = document.getElementById(cardId);
        var status = document.getElementById(statusId);
        status.textContent = resultText;
        card.className = "verdict-card " + (resultText === "PASSED" ? "passed" : "failed");
    }

    /* ---------------- Option 8: Race Condition Demo ---------------- */

    function runRaceConditionDemo() {
        var btn = document.getElementById("btnRunRace");
        btn.disabled = true;
        btn.textContent = "Running Unsafe vs Safe...";

        apiPost("/api/demo/race", {})
            .then(function (data) {
                var raw = data.rawOutput || "";
                renderRaceResults(raw);
                appendConsoleMirror([
                    "--- RUNNING RACE CONDITION DEMO (Option 8) ---",
                    "[OK] Executed RaceConditionDemo.run() (Scenario A + Scenario B).",
                    "------------------------------------------------------------------------"
                ]);
                elements.kpiLastResult.textContent = "[OK] Race Condition Demo Finished";
                elements.kpiLastResult.className = "kpi-status text-success";
            })
            .catch(function () {
                elements.kpiLastResult.textContent = "[ERROR] Cannot reach Java WebServer";
                elements.kpiLastResult.className = "kpi-status text-danger";
            })
            .finally(function () {
                btn.disabled = false;
                btn.textContent = "Run Race Condition Demo";
            });
    }

    function renderRaceResults(raw) {
        document.getElementById("raceEmpty").classList.add("hidden");
        document.getElementById("raceResults").classList.remove("hidden");
        document.getElementById("raceRawOutput").textContent = raw;

        var lines = raw.split(/\r?\n/);
        var scenario = "";
        var mode = "";

        var ra = { unsafe: {}, safe: {} };
        var rb = { unsafe: {}, safe: {} };

        for (var i = 0; i < lines.length; i++) {
            var line = lines[i].trim();
            if (line.indexOf("SCENARIO A:") !== -1) { scenario = "A"; continue; }
            if (line.indexOf("SCENARIO B:") !== -1) { scenario = "B"; continue; }
            if (line.indexOf("--- UNSAFE EXECUTION") !== -1) { mode = "unsafe"; continue; }
            if (line.indexOf("--- SAFE EXECUTION") !== -1) { mode = "safe"; continue; }

            var target = scenario === "A" ? ra[mode] : (scenario === "B" ? rb[mode] : null);
            if (!target) continue;

            if (line.indexOf("Expected Balance:") === 0 || line.indexOf("Expected Total:") === 0) {
                target.expected = afterColon(line);
            } else if (line.indexOf("Actual Balance") === 0 || line.indexOf("Actual Total") === 0) {
                target.actual = afterColon(line);
            } else if (line.indexOf("Rupees Lost") === 0) {
                target.lost = afterColon(line);
            } else if (line.indexOf("UNSAFE RESULT:") === 0 || line.indexOf("SAFE RESULT:") === 0) {
                target.result = afterColon(line);
            }
        }

        document.getElementById("raUnsafeExp").textContent = ra.unsafe.expected || "-";
        document.getElementById("raUnsafeAct").textContent = ra.unsafe.actual || "-";
        document.getElementById("raUnsafeLost").textContent = ra.unsafe.lost || "-";
        setBadge("raUnsafeBadge", ra.unsafe.result || "-");

        document.getElementById("raSafeExp").textContent = ra.safe.expected || "-";
        document.getElementById("raSafeAct").textContent = ra.safe.actual || "-";
        setBadge("raSafeBadge", ra.safe.result || "-");

        document.getElementById("rbUnsafeExp").textContent = rb.unsafe.expected || "-";
        document.getElementById("rbUnsafeAct").textContent = rb.unsafe.actual || "-";
        var unsafeDiff = Math.abs(parseRsNumber(rb.unsafe.expected) - parseRsNumber(rb.unsafe.actual));
        document.getElementById("rbUnsafeDiff").textContent = formatRsInt(unsafeDiff);
        setBadge("rbUnsafeBadge", rb.unsafe.result || "-");

        document.getElementById("rbSafeExp").textContent = rb.safe.expected || "-";
        document.getElementById("rbSafeAct").textContent = rb.safe.actual || "-";
        setBadge("rbSafeBadge", rb.safe.result || "-");
    }

    function setBadge(id, text) {
        var el = document.getElementById(id);
        el.textContent = text;
        var isPassed = text.indexOf("PASSED") === 0;
        el.className = "result-badge " + (isPassed ? "badge-passed" : "badge-failed");
    }

    /* ---------------- Helpers ---------------- */

    function appendConsoleMirror(lines) {
        var text = lines.join("\n") + "\n";
        elements.consoleMirrorOutput.textContent += text;
        elements.consoleMirrorOutput.scrollTop = elements.consoleMirrorOutput.scrollHeight;
    }

    function formatRs(value) {
        var num = Number(value || 0);
        return "Rs. " + num.toLocaleString("en-US", {
            minimumFractionDigits: 2,
            maximumFractionDigits: 2
        });
    }

    function formatRsInt(value) {
        var num = Number(value || 0);
        return "Rs. " + Math.round(num).toLocaleString("en-US");
    }

    function parseRsNumber(text) {
        if (!text) return 0;
        var cleaned = String(text).replace(/Rs\.|,/g, "").trim();
        var val = parseFloat(cleaned);
        return isNaN(val) ? 0 : val;
    }

    function afterColon(line) {
        var idx = line.indexOf(":");
        if (idx === -1) return line;
        return line.substring(idx + 1).trim();
    }
})();
