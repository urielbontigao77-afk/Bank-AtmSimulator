/* JavaBank UI helpers: confirmation dialogs, client-side validation, print. */
(function () {
  'use strict';

  var modalEl = document.getElementById('confirmModal');
  if (modalEl && window.bootstrap) {
    var modal = new bootstrap.Modal(modalEl);
    var titleEl = document.getElementById('confirmTitle');
    var bodyEl = document.getElementById('confirmBody');
    var okBtn = document.getElementById('confirmOk');
    var pending = null;

    function money(value) {
      var n = Number(value);
      if (isNaN(n)) return value;
      return '\u20B1' + n.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    }

    // Build the summary with textContent only (account names come from user input).
    function fillSummary(form) {
      bodyEl.replaceChildren();
      if (form.dataset.confirmText) {
        var p = document.createElement('p');
        p.className = 'mb-0';
        p.textContent = form.dataset.confirmText;
        bodyEl.appendChild(p);
        return;
      }
      form.querySelectorAll('[data-summary]').forEach(function (el) {
        var row = document.createElement('div');
        row.className = 'mb-3';
        var label = document.createElement('div');
        label.className = 'small text-muted text-uppercase';
        label.textContent = el.dataset.label || '';
        var value = document.createElement('div');
        value.className = 'fw-semibold';
        row.appendChild(label);
        row.appendChild(value);
        if (el.tagName === 'SELECT') {
          var opt = el.options[el.selectedIndex];
          value.textContent = opt ? opt.text : '';
          if (opt && opt.dataset.detail) {
            var d = document.createElement('div');
            d.className = 'small text-muted';
            d.textContent = opt.dataset.detail;
            row.appendChild(d);
          }
        } else {
          value.textContent = el.hasAttribute('data-money') ? money(el.value) : el.value;
        }
        bodyEl.appendChild(row);
      });
    }

    document.addEventListener('submit', function (e) {
      var form = e.target;
      if (!form.matches || !form.matches('form[data-confirm-title]')) return;
      if (!form.checkValidity()) {
        e.preventDefault();
        form.classList.add('was-validated');
        return;
      }
      e.preventDefault();
      pending = form;
      titleEl.textContent = form.dataset.confirmTitle;
      okBtn.textContent = form.dataset.confirmButton || 'Confirm';
      okBtn.disabled = false;
      fillSummary(form);
      modal.show();
    });

    okBtn.addEventListener('click', function () {
      if (!pending) return;
      okBtn.disabled = true;        // stop double submits
      pending.submit();             // native submit() does not re-fire the submit event
    });
  }

  // Transfer form: source and destination must differ.
  var transfer = document.getElementById('transferForm');
  if (transfer) {
    var src = transfer.querySelector('[name=sourceId]');
    var dst = transfer.querySelector('[name=destinationId]');
    var check = function () {
      dst.setCustomValidity(src.value && src.value === dst.value ? 'Choose a different destination account.' : '');
    };
    src.addEventListener('change', check);
    dst.addEventListener('change', check);
    check();
  }

  document.querySelectorAll('[data-print]').forEach(function (b) {
    b.addEventListener('click', function () { window.print(); });
  });
})();
