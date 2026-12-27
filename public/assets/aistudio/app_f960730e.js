/* ==========================================================================
   Million Lords Fight Calculator — exact client-side replica of
   https://lordstrategist.com/en/million-lords/tools/fight

   All results reproduce the Symfony API formulas locally; no network calls.
   ========================================================================== */

(() => {
    'use strict';

    /* ---------- LocalStorageManager (same keys as the original app) ---------- */
    const LocalStorageManager = {
        setValue(key, value) {
            try { localStorage.setItem(key, value); } catch (_) { /* storage unavailable */ }
        },
        getValue(key) {
            try { return localStorage.getItem(key); } catch (_) { return null; }
        },
        restoreValue(key, target, coeffDiviser = 1) {
            if (coeffDiviser < 1) coeffDiviser = 1;
            const value = this.getValue(key);
            if (value) target.value = value / coeffDiviser;
        }
    };

    /* ---------- Convert.convertUnit (3 significant digits, no space) ---------- */
    function convertUnit(value) {
        let unit = '';
        let num = value;

        if (value >= 1_000_000_000_000) {
            unit = 'T';
            num = value / 1_000_000_000_000;
        } else if (value >= 1_000_000_000) {
            unit = 'G';
            num = value / 1_000_000_000;
        } else if (value >= 1_000_000) {
            unit = 'M';
            num = value / 1_000_000;
        } else if (value >= 1_000) {
            unit = 'K';
            num = value / 1_000;
        }

        if (num >= 100) num = Math.round(num);
        else if (num >= 10) num = Math.round(num * 10) / 10;
        else num = Math.round(num * 100) / 100;

        return num + unit;
    }

    /* ---------- Target lookups (mirrors Stimulus targets) ---------- */
    const levelUpTarget = (name) =>
        document.querySelector(`[data-tools--million-lord--level-up-target="${name}"]`);
    const fightTarget = (name) =>
        document.querySelector(`[data-tools--million-lord--fight-prevision-target="${name}"]`);
    const enemyTarget = (name) =>
        document.querySelector(`[data-tools--million-lord--troop-enemy-target="${name}"]`);

    /* ==========================================================================
       CARD 1 — LEVEL UP
       ========================================================================== */
    const LEVEL_UP_OUTPUTS = [
        'levelUp_NecessaryExperience',
        'levelUp_TroopWon',
        'levelUp_TotalTroopWon',
        'levelUp_VpWon'
    ];

    function setLevelUpError(message) {
        LEVEL_UP_OUTPUTS.forEach((name) => { levelUpTarget(name).textContent = message; });
    }

    function levelUpCalcul() {
        const initialLevel = parseInt(levelUpTarget('levelUp_initialLevel').value, 10) || 0;
        const leagueValue = parseFloat(levelUpTarget('levelUp_league').value) || 0;

        LocalStorageManager.setValue('LevelUp_initialLevel', initialLevel);
        LocalStorageManager.setValue('LevelUp_leagueValue', leagueValue);

        if (initialLevel < 1) {
            setLevelUpError('NaN');
            return;
        }

        try {
            const p = Math.pow(leagueValue, initialLevel - 1);
            const necessaryExperience = Math.floor(50 * Math.pow(1.3, initialLevel - 1));
            const troopWon = Math.floor(50 * p);
            const totalTroopWon = initialLevel > 1
                ? Math.floor(50 * (p - 1) / (leagueValue * (leagueValue - 1)))
                : 0;
            const vpWon = Math.floor(troopWon / 600);

            levelUpTarget('levelUp_NecessaryExperience').textContent = convertUnit(necessaryExperience);
            levelUpTarget('levelUp_TroopWon').textContent = convertUnit(troopWon);
            levelUpTarget('levelUp_TotalTroopWon').textContent = convertUnit(totalTroopWon);
            levelUpTarget('levelUp_VpWon').textContent = convertUnit(vpWon);
        } catch (_) {
            setLevelUpError('NaN');
        }
    }

    function restoreLevelUpValues() {
        LocalStorageManager.restoreValue('LevelUp_initialLevel', levelUpTarget('levelUp_initialLevel'));
        LocalStorageManager.restoreValue('LevelUp_leagueValue', levelUpTarget('levelUp_league'));
    }

    /* ==========================================================================
       CARD 2 — FIGHT PREVISION
       ========================================================================== */
    const FIGHT_ERROR_OUTPUTS = [
        'fight_winner',
        'fight_attacker_troop_lost',
        'fight_defender_troop_lost',
        'fight_attacker_permanently_troop_lost',
        'fight_defender_permanently_troop_lost',
        'fight_attacker_gold_gain',
        'fight_defender_gold_gain'
    ];

    function setFightError(message) {
        FIGHT_ERROR_OUTPUTS.forEach((name) => { fightTarget(name).textContent = message; });
    }

    function fightPrevisionCalcul() {
        const rawAttackerTroops = parseFloat(fightTarget('fight_attacker_nbOfTroops').value) || 0;
        const attackerUnitSelected = parseInt(fightTarget('fight_attacker_unitSelected').value, 10) || 1;
        const rawDefenderTroops = parseFloat(fightTarget('fight_defender_nbOfTroops').value) || 0;
        const defenderUnitSelected = parseInt(fightTarget('fight_defender_unitSelected').value, 10) || 1;

        const attackerSurvivability = parseInt(fightTarget('fight_attacker_survivability').value, 10) || 0;
        const defenderSurvivability = parseInt(fightTarget('fight_defender_survivability').value, 10) || 0;
        const attackerPercentage = parseInt(fightTarget('fight_attacker_percentage').value, 10) || 0;
        const defenderPercentage = parseInt(fightTarget('fight_defender_percentage').value, 10) || 0;
        const attackerGoldGainPercentage = parseInt(fightTarget('fight_attacker_gold_gain_percentage').value, 10) || 0;
        const defenderGoldGainPercentage = parseInt(fightTarget('fight_defender_gold_gain_percentage').value, 10) || 0;
        const targetCityLevel = parseInt(fightTarget('fight_targetCityLevel').value, 10) || 0;

        LocalStorageManager.setValue('fight_attackerNbOfTroops', rawAttackerTroops);
        LocalStorageManager.setValue('fight_attackerUnitSelected', attackerUnitSelected);
        LocalStorageManager.setValue('fight_defenderNbOfTroops', rawDefenderTroops);
        LocalStorageManager.setValue('fight_defenderUnitSelected', defenderUnitSelected);
        LocalStorageManager.setValue('fight_attackerSurvivability', attackerSurvivability);
        LocalStorageManager.setValue('fight_defenderSurvivability', defenderSurvivability);
        LocalStorageManager.setValue('fight_attackerPercentage', attackerPercentage);
        LocalStorageManager.setValue('fight_defenderPercentage', defenderPercentage);
        LocalStorageManager.setValue('fight_attackerGoldGainPercentage', attackerGoldGainPercentage);
        LocalStorageManager.setValue('fight_defenderGoldGainPercentage', defenderGoldGainPercentage);
        LocalStorageManager.setValue('fight_targetCityLevel', targetCityLevel);

        try {
            const A = rawAttackerTroops * attackerUnitSelected;
            const D = rawDefenderTroops * defenderUnitSelected;

            // Server validation constraints
            if (A < 0 || D < 0 || targetCityLevel < 0 ||
                attackerSurvivability < 0 || attackerSurvivability > 90 ||
                defenderSurvivability < 0 || defenderSurvivability > 90 ||
                attackerPercentage < 0 || defenderPercentage < 0 ||
                attackerGoldGainPercentage < 0 || defenderGoldGainPercentage < 0) {
                throw new Error('NaN');
            }

            const pa = 1 + attackerPercentage / 100;
            const pd = 1 + defenderPercentage / 100;
            const city = targetCityLevel;
            const M0 = 1 + 0.03 * city;
            const goldFactor = M0 + (pd - 1);

            let winner;
            let attackerTroopLost;
            let defenderTroopLost;
            let attackerGoldGain;
            let defenderGoldGain;

            const K = (175 / 3) * Math.pow(1.2, city);

            if (D <= 0) {
                // Even with no defending troops, the city itself contributes K effective defense
                const De = K;
                const Ae = A * pa;
                if (Ae > De) {
                    winner = 'Attacker';
                    attackerTroopLost = Ae > 0
                        ? Math.floor((0.3 * De + (0.7 * De * De) / Ae) / pa)
                        : A;
                } else {
                    winner = 'Defender';
                    attackerTroopLost = A;
                }
                defenderTroopLost = 0;
                attackerGoldGain = 0;
                defenderGoldGain = 0;
            } else {
                // Defensive multiplier: M0 + (pd - 1) + (175/3) * 1.2^city / D
                const F = goldFactor + K / D;
                const Ae = A * pa;
                const De = D * F;

                if (Ae > De) {
                    winner = 'Attacker';
                    attackerTroopLost = Ae > 0
                        ? Math.floor((0.3 * De + (0.7 * De * De) / Ae) / pa)
                        : A;
                    defenderTroopLost = D;
                } else {
                    winner = 'Defender';
                    attackerTroopLost = A;
                    defenderTroopLost = De > 0
                        ? Math.floor((0.3 * Ae + (0.7 * Ae * Ae) / De) / F)
                        : D;
                }

                attackerGoldGain = Math.floor(defenderTroopLost * attackerGoldGainPercentage / 100);
                defenderGoldGain = Math.floor(attackerTroopLost * (goldFactor / F) * defenderGoldGainPercentage / 100);
            }

            const attackerPermanentLost = Math.floor(attackerTroopLost * (1 - attackerSurvivability / 100));
            const defenderPermanentLost = Math.floor(defenderTroopLost * (1 - defenderSurvivability / 100));

            fightTarget('fight_winner').textContent = winner;
            fightTarget('fight_winner_border').style.borderColor =
                winner === 'Defender' ? '#6969ff' : '#f86767';

            fightTarget('fight_attacker_troop_lost').textContent = convertUnit(attackerTroopLost);
            fightTarget('fight_defender_troop_lost').textContent = convertUnit(defenderTroopLost);
            fightTarget('fight_attacker_permanently_troop_lost').textContent = convertUnit(attackerPermanentLost);
            fightTarget('fight_defender_permanently_troop_lost').textContent = convertUnit(defenderPermanentLost);
            fightTarget('fight_attacker_gold_gain').textContent = convertUnit(attackerGoldGain);
            fightTarget('fight_defender_gold_gain').textContent = convertUnit(defenderGoldGain);
        } catch (_) {
            setFightError('NaN');
        }
    }

    function restoreFightValues() {
        LocalStorageManager.restoreValue('fight_attackerUnitSelected', fightTarget('fight_attacker_unitSelected'));
        LocalStorageManager.restoreValue('fight_attackerNbOfTroops', fightTarget('fight_attacker_nbOfTroops'));
        LocalStorageManager.restoreValue('fight_defenderUnitSelected', fightTarget('fight_defender_unitSelected'));
        LocalStorageManager.restoreValue('fight_defenderNbOfTroops', fightTarget('fight_defender_nbOfTroops'));
        LocalStorageManager.restoreValue('fight_attackerSurvivability', fightTarget('fight_attacker_survivability'));
        LocalStorageManager.restoreValue('fight_defenderSurvivability', fightTarget('fight_defender_survivability'));
        LocalStorageManager.restoreValue('fight_attackerPercentage', fightTarget('fight_attacker_percentage'));
        LocalStorageManager.restoreValue('fight_defenderPercentage', fightTarget('fight_defender_percentage'));
        LocalStorageManager.restoreValue('fight_attackerGoldGainPercentage', fightTarget('fight_attacker_gold_gain_percentage'));
        LocalStorageManager.restoreValue('fight_defenderGoldGainPercentage', fightTarget('fight_defender_gold_gain_percentage'));
        LocalStorageManager.restoreValue('fight_targetCityLevel', fightTarget('fight_targetCityLevel'));
    }

    /* ==========================================================================
       CARD 3 — ENEMY TROOPS / VP PER TROOPS
       ========================================================================== */
    function troopEnemyCalcul() {
        const coef = parseInt(enemyTarget('enemyTroop_numberOfVPEnemySelect').value, 10) || 0;
        const vp = parseFloat(enemyTarget('enemyTroop_numberOfVPEnemy').value * coef) || 0;
        const cities = parseInt(enemyTarget('enemyTroop_numberOfCitiesEnemy').value, 10) || 0;
        const level = parseInt(enemyTarget('enemyTroop_averageLevelOfCities').value, 10) || 0;

        LocalStorageManager.setValue('enemyTroop_numberOfVPEnemy_coef', coef);
        LocalStorageManager.setValue('enemyTroop_numberOfVPEnemy', vp);
        LocalStorageManager.setValue('enemyTroop_numberOfCitiesEnemy', cities);
        LocalStorageManager.setValue('enemyTroop_averageLevelOfCities', level);

        try {
            if (vp < 0) throw new Error('NaN');
            const decay = Math.ceil(cities * 12000 * Math.pow(1.115, level - 1));
            const result = vp * 600 - decay;
            if (result < 0) throw new Error('NaN');
            enemyTarget('enemyTroop_resultNumberOfTroopsEnemy').textContent = convertUnit(result);
        } catch (_) {
            enemyTarget('enemyTroop_resultNumberOfTroopsEnemy').textContent = 'NaN';
        }
    }

    function troopVPCalcul() {
        const coef = parseInt(enemyTarget('enemyTroop_numberOftroopsSelect').value, 10) || 0;
        const troops = parseFloat(enemyTarget('enemyTroop_numberOftroops').value * coef) || 0;

        LocalStorageManager.setValue('enemyTroop_numberOfTroops_coef', coef);
        LocalStorageManager.setValue('enemyTroop_numberOfTroops', troops);

        if (troops <= 0) {
            enemyTarget('enemyTroop_resultNumberOfVP').textContent = '0';
            return;
        }

        try {
            enemyTarget('enemyTroop_resultNumberOfVP').textContent = convertUnit(Math.floor(troops / 600));
        } catch (_) {
            enemyTarget('enemyTroop_resultNumberOfVP').textContent = '0';
        }
    }

    function restoreTroopEnemyValues() {
        LocalStorageManager.restoreValue('enemyTroop_numberOfVPEnemy_coef', enemyTarget('enemyTroop_numberOfVPEnemySelect'));
        LocalStorageManager.restoreValue('enemyTroop_numberOfVPEnemy', enemyTarget('enemyTroop_numberOfVPEnemy'), enemyTarget('enemyTroop_numberOfVPEnemySelect').value);
        LocalStorageManager.restoreValue('enemyTroop_numberOfCitiesEnemy', enemyTarget('enemyTroop_numberOfCitiesEnemy'));
        LocalStorageManager.restoreValue('enemyTroop_averageLevelOfCities', enemyTarget('enemyTroop_averageLevelOfCities'));

        LocalStorageManager.restoreValue('enemyTroop_numberOfTroops_coef', enemyTarget('enemyTroop_numberOftroopsSelect'));
        LocalStorageManager.restoreValue('enemyTroop_numberOfTroops', enemyTarget('enemyTroop_numberOftroops'), enemyTarget('enemyTroop_numberOftroopsSelect').value);
    }

    /* ==========================================================================
       CARD TOOL CONTROLLER — rotate tips / switch sub-tools
       ========================================================================== */
    function setupCardToolActions() {
        document.querySelectorAll('[data-action="click->card-tool#rotateCard"]').forEach((btn) => {
            btn.addEventListener('click', () => {
                const id = btn.getAttribute('data-card-tool-element-id-param');
                const el = document.getElementById(id);
                if (el) el.classList.toggle('rotate');
            });
        });

        document.querySelectorAll('[data-action="click->card-tool#switchTools"]').forEach((link) => {
            link.addEventListener('click', (event) => {
                event.preventDefault();
                const id1 = link.getAttribute('data-card-tool-element-id1-param');
                const id2 = link.getAttribute('data-card-tool-element-id2-param');
                const el1 = document.getElementById(id1);
                const el2 = document.getElementById(id2);
                if (el1 && el2) {
                    el1.classList.add('hidden');
                    el2.classList.remove('hidden');
                }
            });
        });
    }

    /* ==========================================================================
       EVENT WIRING / CONNECT
       ========================================================================== */
    function init() {
        // Level Up
        [levelUpTarget('levelUp_initialLevel'), levelUpTarget('levelUp_league')].forEach((el) => {
            el.addEventListener('input', levelUpCalcul);
            el.addEventListener('change', levelUpCalcul);
        });

        // Fight (all inputs + selects)
        document.querySelectorAll('[data-tools--million-lord--fight-prevision-target]').forEach((el) => {
            el.addEventListener('input', fightPrevisionCalcul);
            el.addEventListener('change', fightPrevisionCalcul);
        });

        // Enemy Troops / VP
        document.querySelectorAll('[data-tools--million-lord--troop-enemy-target]').forEach((el) => {
            el.addEventListener('input', () => {
                troopEnemyCalcul();
                troopVPCalcul();
            });
            el.addEventListener('change', () => {
                troopEnemyCalcul();
                troopVPCalcul();
            });
        });

        setupCardToolActions();

        // Stimulus connect(): restore then calculate
        try { restoreLevelUpValues(); } catch (_) {}
        levelUpCalcul();

        try { restoreFightValues(); } catch (_) {}
        fightPrevisionCalcul();

        try { restoreTroopEnemyValues(); } catch (_) {}
        troopEnemyCalcul();
        troopVPCalcul();
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }
})();
