
(() => {
    const INTERVAL = 3000;
    let osvjezavanjeUToku = false;

    async function osvjeziTabelu() {
        if (osvjezavanjeUToku || document.hidden) {
            return;
        }

        const trenutnaTabela = document.getElementById(
            'razmjene-tabela-container'
        );

        const forma = document.querySelector(
            'form[action="/razmjene"]'
        );

        if (!trenutnaTabela || !forma) {
            return;
        }

        osvjezavanjeUToku = true;

        try {
            const parametri = new URLSearchParams(
                new FormData(forma)
            );

            const odgovor = await fetch(
                `/razmjene/tabela?${parametri.toString()}`,
                {
                    method: 'GET',
                    headers: {
                        'X-Requested-With': 'XMLHttpRequest'
                    },
                    cache: 'no-store'
                }
            );

            if (!odgovor.ok) {
                throw new Error(
                    `Greška pri osvježavanju: ${odgovor.status}`
                );
            }

            const html = await odgovor.text();

            const privremeniElement = document.createElement('div');
            privremeniElement.innerHTML = html;

            const novaTabela = privremeniElement.querySelector(
                '#razmjene-tabela-container'
            );

            if (novaTabela) {
                const staraTabela = document.getElementById(
                    'razmjene-tabela-container'
                );

                staraTabela.replaceWith(novaTabela);
            }

        } catch (greska) {
            console.error(
                'Automatsko osvježavanje nije uspjelo:',
                greska
            );
        } finally {
            osvjezavanjeUToku = false;
        }
    }

    // Automatsko osvježavanje svakih 3 sekunde
    setInterval(osvjeziTabelu, INTERVAL);

})();
