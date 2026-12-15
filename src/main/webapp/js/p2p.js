$(function () {
    var offerForm = $('#offer-form');
    var coinSelect = offerForm.find('[name="coinId"]');
    if (coinSelect.find('option').length === 0) return;

    var priceInput = offerForm.find('[name="price"]');
    var priceHint = $('#price-hint');
    var amountInput = offerForm.find('[name="amount"]');
    var balanceHint = $('#balance-hint');
    var maxButton = $('#max-btn');

    var deviation = parseFloat(offerForm.attr('data-max-deviation')) / 100;
    var usdtBalance = parseFloat(offerForm.attr('data-usdt-balance')) || 0;

    function round8(value) {
        return Math.round(value * 1e8) / 1e8;
    }
    function formatPrice(value) {
        return round8(value).toFixed(8).replace(/\.?0+$/, '');
    }
    function selected() {
        return coinSelect.find('option:selected');
    }
    function marketPrice() {
        return parseFloat(selected().attr('data-price'));
    }
    function isSell() {
        return offerForm.find('[name="side"]:checked').val() === 'SELL';
    }
    function coinBalance() {
        return parseFloat(selected().attr('data-balance')) || 0;
    }
    function coinSymbol() {
        return $.trim(selected().text());
    }

    function updateHint() {
        var market = marketPrice();
        var min = round8(market * (1 - deviation));
        var max = round8(market * (1 + deviation));

        var digits = market >= 1 ? 2 : 6;
        var k = Math.pow(10, digits);
        priceHint.text('Рынок ' + market.toFixed(digits) + ' · от '
            + (Math.ceil(min * k) / k).toFixed(digits) + ' до ' + (Math.floor(max * k) / k).toFixed(digits));

        var typed = parseFloat(priceInput.val().replace(',', '.'));
        priceHint.toggleClass('pnl-negative', !isNaN(typed) && (typed < min || typed > max));
    }

    function fillMarketPrice() {
        priceInput.val(formatPrice(marketPrice()));
        updateHint();
    }

    function maxAmount() {
        if (isSell()) {
            return coinBalance();
        }
        var price = parseFloat(priceInput.val().replace(',', '.'));
        if (isNaN(price) || price <= 0) return 0;
        return Math.floor(usdtBalance / price * 1e8) / 1e8;
    }

    function updateBalanceHint() {
        if (isSell()) {
            balanceHint.text('Доступно: ' + formatPrice(coinBalance()) + ' ' + coinSymbol());
        } else {
            balanceHint.text('Доступно: ' + formatPrice(usdtBalance) + ' USDT (хватит на '
                + formatPrice(maxAmount()) + ' ' + coinSymbol() + ')');
        }
        var typed = parseFloat(amountInput.val().replace(',', '.'));
        balanceHint.toggleClass('pnl-negative', !isNaN(typed) && typed > maxAmount());
    }

    function refreshPrices() {
        if (document.hidden) return;

        $.ajax({
            url: appUrl('/market'),
            type: 'GET',
            success: function (prices) {
                $.each(prices, function (i, p) {
                    coinSelect.find('option[value="' + p.id + '"]').attr('data-price', p.price);
                });
                updateHint();
            }
        });
    }

    maxButton.on('click', function () {
        amountInput.val(formatPrice(maxAmount()));
        updateBalanceHint();
    });
    amountInput.on('input', updateBalanceHint);
    offerForm.find('[name="side"]').on('change', updateBalanceHint);
    coinSelect.on('change', function () {
        fillMarketPrice();
        updateBalanceHint();
    });
    priceInput.on('input', function () {
        updateHint();
        updateBalanceHint();
    });

    fillMarketPrice();
    updateBalanceHint();
    setInterval(refreshPrices, 5000);
});
