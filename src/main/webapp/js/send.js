$(function () {
    $('[data-copy]').on('click', function () {
        navigator.clipboard.writeText($(this).attr('data-copy'))
            .then(function () {
                showToast('Адрес скопирован', true);
            })
            .catch(function () {
                showToast('Не удалось скопировать, выделите адрес вручную', false);
            });
    });

    var sendForm = $('#send-form');
    if (sendForm.length === 0) return;

    var coinSelect = sendForm.find('[name="coinId"]');
    var amountInput = sendForm.find('[name="amount"]');
    var hint = $('#send-hint');
    var maxButton = $('#send-max');

    function trim(text) {
        return text.indexOf('.') >= 0 ? text.replace(/\.?0+$/, '') : text;
    }

    function balance() {
        var option = coinSelect.find('option:selected');
        if (option.attr('data-symbol') !== 'USDT') {
            return trim(option.attr('data-balance'));
        }
        var free = Math.max(0, parseFloat(option.attr('data-balance')) - parseFloat(sendForm.attr('data-start-bonus')));
        return trim((Math.floor(free * 1e8) / 1e8).toFixed(8));
    }

    function updateHint() {
        hint.text('Доступно: ' + balance() + ' ' + coinSelect.find('option:selected').attr('data-symbol'));
        var typed = parseFloat(amountInput.val().replace(',', '.'));
        hint.toggleClass('pnl-negative', !isNaN(typed) && typed > parseFloat(balance()));
    }

    maxButton.on('click', function () {
        amountInput.val(balance());
        updateHint();
    });
    amountInput.on('input', updateHint);
    coinSelect.on('change', updateHint);
    updateHint();
});
