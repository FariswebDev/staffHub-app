(function () {
    'use strict';

    // ---- Mobile sidebar ----
    var sidebar = document.getElementById('sidebar');
    var backdrop = document.getElementById('backdrop');
    var toggle = document.getElementById('menuToggle');

    function closeSidebar() {
        if (sidebar) { sidebar.classList.remove('open'); }
        if (backdrop) { backdrop.classList.remove('show'); }
    }

    if (toggle && sidebar) {
        toggle.addEventListener('click', function () {
            sidebar.classList.toggle('open');
            if (backdrop) { backdrop.classList.toggle('show'); }
        });
    }
    if (backdrop) { backdrop.addEventListener('click', closeSidebar); }

    // ---- Confirmation dialog for forms marked with data-confirm ----
    var pendingForm = null;
    var modal = document.createElement('div');
    modal.className = 'modal';
    modal.innerHTML =
        '<div class="modal-box" role="dialog" aria-modal="true">' +
        '<h3>Please confirm</h3>' +
        '<p id="modalMessage"></p>' +
        '<div class="modal-actions">' +
        '<button type="button" class="btn btn-light" id="modalCancel">Cancel</button>' +
        '<button type="button" class="btn btn-danger" id="modalOk">Delete</button>' +
        '</div></div>';
    document.body.appendChild(modal);

    function hideModal() {
        modal.classList.remove('show');
        pendingForm = null;
    }

    document.addEventListener('submit', function (event) {
        var form = event.target;
        if (form && form.getAttribute && form.getAttribute('data-confirm')) {
            event.preventDefault();
            pendingForm = form;
            document.getElementById('modalMessage').textContent = form.getAttribute('data-confirm');
            document.getElementById('modalOk').textContent = form.getAttribute('data-confirm-label') || 'Delete';
            modal.classList.add('show');
        }
    });

    document.getElementById('modalCancel').addEventListener('click', hideModal);
    modal.addEventListener('click', function (event) {
        if (event.target === modal) { hideModal(); }
    });
    document.addEventListener('keydown', function (event) {
        if (event.key === 'Escape') { hideModal(); closeSidebar(); }
    });
    document.getElementById('modalOk').addEventListener('click', function () {
        if (pendingForm) {
            var form = pendingForm;
            pendingForm = null;
            form.submit(); // native submit does not fire the "submit" event again
        }
    });

    // ---- Attendance sheet: "mark all" buttons and live counters ----
    var sheet = document.getElementById('attendanceForm');
    if (sheet) {
        var presentCounter = document.getElementById('presentCount');
        var absentCounter = document.getElementById('absentCount');

        var updateCounters = function () {
            var present = sheet.querySelectorAll('input[type="radio"][value="PRESENT"]:checked').length;
            var absent = sheet.querySelectorAll('input[type="radio"][value="ABSENT"]:checked').length;
            if (presentCounter) { presentCounter.textContent = present; }
            if (absentCounter) { absentCounter.textContent = absent; }
        };

        sheet.addEventListener('change', updateCounters);

        document.querySelectorAll('[data-mark-all]').forEach(function (button) {
            button.addEventListener('click', function () {
                var value = button.getAttribute('data-mark-all');
                sheet.querySelectorAll('input[type="radio"][value="' + value + '"]').forEach(function (radio) {
                    radio.checked = true;
                });
                updateCounters();
            });
        });
        updateCounters();
    }

    // ---- Print button (payslip) ----
    document.querySelectorAll('[data-print]').forEach(function (button) {
        button.addEventListener('click', function () { window.print(); });
    });

    // ---- Scan page: focus the ID box so a USB scanner can type straight into it ----
    var scanBox = document.getElementById('fingerprintId');
    if (scanBox && document.getElementById('scanForm')) { scanBox.focus(); }

    // ---- Live clock on the scan page ----
    var clock = document.getElementById('clock');
    if (clock) {
        var tick = function () { clock.textContent = new Date().toLocaleTimeString('en-GB'); };
        tick();
        setInterval(tick, 1000);
    }

    // ---- Auto-hide success messages ----
    document.querySelectorAll('.alert-success').forEach(function (alertBox) {
        setTimeout(function () { alertBox.classList.add('fade-out'); }, 4500);
    });
})();
