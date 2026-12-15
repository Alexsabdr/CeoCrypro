$(function () {
    if ($('[data-position-row]').length === 0) return;

    function paintPnl(el, value) {
        var n = parseFloat(value);
        el.removeClass('pnl-positive pnl-negative');
        if (n > 0) {
            el.addClass('pnl-positive');
        } else if (n < 0) {
            el.addClass('pnl-negative');
        }
    }

    function trimNum(raw, digits) {
        return parseFloat(raw).toFixed(digits);
    }

    function refreshPositions() {
        if (document.hidden) return;

        $.ajax({
            url: appUrl('/positions'),
            type: 'GET',
            success: function (list) {
                var open = {};
                $.each(list, function (i, p) {
                    open[p.id] = p;
                });

                var changed = false;
                $('[data-position-row]').each(function () {
                    var row = $(this);
                    var p = open[row.attr('data-id')];
                    if (!p) {
                        changed = true;
                        return;
                    }

                    var pnl = row.find('[data-pnl]');
                    var pct = row.find('[data-pnl-percent]');
                    var liq = row.find('[data-liq]');

                    pnl.text(trimNum(p.pnl, 4));
                    paintPnl(pnl, p.pnl);
                    pct.text(trimNum(p.pnlPercent, 2) + '%');
                    paintPnl(pct, p.pnlPercent);
                    liq.text(trimNum(p.liquidationPrice, 4));
                });

                if (changed) {
                    window.location.reload();
                }
            }
        });
    }

    setInterval(refreshPositions, 3000);
});
