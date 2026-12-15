$(function () {
    var tradeForm = $('#trade-form');
    if (tradeForm.length === 0) return;

    if (tradeForm.attr('data-usdt-balance') === '') {
        $('#trade-hint').parent().prop('hidden', true);
        return;
    }

    var coinSelect = tradeForm.find('[name="coinId"]');
    var amountInput = tradeForm.find('[name="amount"]');
    var maxFlag = tradeForm.find('[name="max"]');
    var hint = $('#trade-hint');
    var maxButton = $('#trade-max');

    function selected() {
        return coinSelect.find('option:selected');
    }
    function side() {
        return tradeForm.find('[name="side"]:checked').val();
    }
    function usdt() {
        return parseFloat(tradeForm.attr('data-usdt-balance'));
    }
    function trim(text) {
        return text.indexOf('.') >= 0 ? text.replace(/\.?0+$/, '') : text;
    }

    function maxAmount() {
        if (side() === 'SELL') {
            return trim(selected().attr('data-balance'));
        }
        var amount = Math.floor(usdt() / parseFloat(selected().attr('data-price')) * 1e8) / 1e8;
        return trim(amount.toFixed(8));
    }

    function updateHint() {
        var symbol = selected().attr('data-symbol');
        if (side() === 'SELL') {
            hint.text('Доступно: ' + trim(selected().attr('data-balance')) + ' ' + symbol);
            maxButton.text('Продать всё');
        } else {
            hint.text('Доступно: ' + usdt().toFixed(2) + ' USDT ≈ ' + maxAmount() + ' ' + symbol);
            maxButton.text('Купить на все');
        }
        var typed = parseFloat(amountInput.val().replace(',', '.'));
        hint.toggleClass('pnl-negative', !isNaN(typed) && typed > parseFloat(maxAmount()));
    }

    function reset() {
        if (maxFlag.val() === '1') {
            amountInput.val('');
            maxFlag.val('');
        }
        updateHint();
    }

    maxButton.on('click', function () {
        amountInput.val(maxAmount());
        maxFlag.val('1');
        updateHint();
    });
    amountInput.on('input', function () {
        maxFlag.val('');
        updateHint();
    });
    coinSelect.on('change', reset);
    tradeForm.find('[name="side"]').on('change', reset);

    updateHint();
});
