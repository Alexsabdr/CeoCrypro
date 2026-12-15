var ctx = $('meta[name="ctx"]').attr('content') || '';

function appUrl(path) {
    return ctx + path;
}

function errorText(xhr) {
    if (xhr.responseJSON && xhr.responseJSON.messages) {
        return xhr.responseJSON.messages.join('\n');
    }
    return 'Ошибка сервера (' + xhr.status + ')';
}

$.ajaxSetup({
    dataType: 'json',
    cache: false
});

$(document).ajaxError(function (event, xhr) {
    if (xhr.status === 401) {
        window.location.href = appUrl('/login');
    }
});

function showToast(text, isOk) {
    if (!text) return;

    var container = $('#toasts');
    if (container.length === 0) {
        container = $('<div id="toasts"></div>').appendTo('body');
    }

    var toast = $('<div class="toast" role="status"></div>').text(text);
    if (!isOk) {
        toast.addClass('error');
    }
    container.append(toast);

    setTimeout(function () {
        toast.addClass('show');
    }, 20);

    setTimeout(function () {
        toast.removeClass('show');
        setTimeout(function () {
            toast.remove();
        }, 300);
    }, 3500);
}

var TOAST_KEY = 'pendingToast';

function showToastAfterReload(text) {
    if (text) sessionStorage.setItem(TOAST_KEY, text);
}

function showMessage(box, text, isOk) {
    box = $(box);
    if (box.length === 0) {
        showToast(text, isOk);
        return;
    }

    box.text(text || '').removeClass('ok error');
    if (text) {
        box.addClass(isOk ? 'ok' : 'error');
    }
}

$(function () {
    var pending = sessionStorage.getItem(TOAST_KEY);
    if (pending) {
        sessionStorage.removeItem(TOAST_KEY);
        showToast(pending, true);
    }
});

$(document).on('submit', 'form[data-ajax]', function (e) {
    e.preventDefault();

    var form = $(this);
    var confirmText = form.data('confirm');
    if (confirmText && !confirm(confirmText)) {
        return;
    }

    var box = form.find('[data-message]');
    var buttons = form.find('button, input[type="submit"]');
    var pressed = form.find('[type="submit"]').first();

    buttons.prop('disabled', true);
    pressed.addClass('is-loading');
    showMessage(box, form.data('pending') || '', true);

    var options = {
        url: form.attr('action'),
        type: 'POST'
    };
    if (form.attr('enctype') === 'multipart/form-data') {
        options.data = new FormData(this);
        options.processData = false;
        options.contentType = false;
    } else {
        options.data = form.serialize();
    }

    options.success = function (data) {
        var message = data ? data.message : '';

        if (form.is('[data-follow]') && data && data.redirect) {
            showToastAfterReload(message);
            window.location.href = data.redirect;
            return;
        }
        if (form.is('[data-reload]')) {
            form.closest('tr').addClass('row-done');
            showMessage(box, message, true);
            showToastAfterReload(message);
            setTimeout(function () {
                window.location.reload();
            }, 600);
            return;
        }
        showMessage(box, message, true);
        form[0].reset();
        buttons.prop('disabled', false);
        pressed.removeClass('is-loading');
    };

    options.error = function (xhr) {
        showMessage(box, errorText(xhr), false);
        buttons.prop('disabled', false);
        pressed.removeClass('is-loading');
    };

    $.ajax(options);
});
