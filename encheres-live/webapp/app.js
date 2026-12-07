const $lots = document.getElementById('lots');
const $events = document.getElementById('events');
const $formCreer = document.getElementById('form-creer');

// Créer un lot
$formCreer.addEventListener('submit', async (e) => {
    e.preventDefault();
    const body = new URLSearchParams({
        nom: document.getElementById('nom').value,
        prixDepart: document.getElementById('prixDepart').value,
        duree: document.getElementById('duree').value,
    });
    const res = await fetch('/api/creer', { method: 'POST', body });
    if (res.ok) $formCreer.reset();
});

// Enchérir
async function encherir(lotId, nom) {
    const montant = prompt(`Votre offre pour "${nom}" (DT) :`);
    if (!montant) return;
    const encherisseur = prompt('Votre nom :') || 'Anonyme';
    const body = new URLSearchParams({ lotId, encherisseur, montant });
    const res = await fetch('/api/enchere', { method: 'POST', body });
    if (!res.ok) {
        const err = await res.json();
        alert('Erreur : ' + err.erreur);
    }
}

// Rafraîchir les lots
async function chargerLots() {
    const res = await fetch('/api/lots');
    const lots = await res.json();
    if (lots.length === 0) {
        $lots.innerHTML = '<p class="vide">Aucun lot ouvert. Créez-en un !</p>';
        return;
    }
    $lots.innerHTML = lots.map(l => `
        <div class="lot">
            <div class="lot-info">
                <strong>${l.nom}</strong>
                <small>Meilleure offre : ${l.meilleureOffre.toFixed(2)} DT
                    ${l.meilleurEncherisseur ? ' — ' + l.meilleurEncherisseur : ''}</small>
            </div>
            <div class="lot-actions">
                <button class="encherir" onclick="encherir('${l.id}', '${l.nom.replace(/'/g, "\\'")}')">
                    Enchérir
                </button>
            </div>
        </div>
    `).join('');
}

// Rafraîchir les événements
async function chargerEvents() {
    const res = await fetch('/api/events');
    const events = await res.json();
    $events.innerHTML = events.slice().reverse().map(e => `
        <li><span class="tag">[${e.type}]</span>${e.message}</li>
    `).join('') || '<li class="vide">Aucun événement</li>';
}

// Polling toutes les 1 s
chargerLots();
chargerEvents();
setInterval(chargerLots, 1000);
setInterval(chargerEvents, 1000);