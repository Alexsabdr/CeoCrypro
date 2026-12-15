$(function () {
    var withdrawForm = $('#withdraw-form');
    if (withdrawForm.length === 0) return;

    var amountInput = withdrawForm.find('[name="amount"]');
    var balanceHint = $('#balance-hint');
    var maxButton = $('#max-btn');

    var raw = String(withdrawForm.attr('data-balance'));
    var balanceText = raw.indexOf('.') >= 0 ? raw.replace(/\.?0+$/, '') : raw;

    function updateHint() {
        balanceHint.text('Доступно к выводу: ' + balanceText + ' USDT');
        var typed = parseFloat(amountInput.val().replace(',', '.'));
        balanceHint.toggleClass('pnl-negative', !isNaN(typed) && typed > parseFloat(raw));
    }

    maxButton.on('click', function () {
        amountInput.val(balanceText);
        updateHint();
    });
    amountInput.on('input', updateHint);
    updateHint();
});
