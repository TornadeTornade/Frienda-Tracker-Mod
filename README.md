# 🎮 Frienda Tracker — Minecraft Mod

[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.11-brightgreen.svg)](https://minecraft.net)
[![Loader](https://img.shields.io/badge/Loader-Fabric-blue.svg)](#)
[![Database](https://img.shields.io/badge/Database-Supabase-emerald.svg)](https://supabase.com)
[![License](https://img.shields.io/badge/License-All%20Rights%20Reserved-red.svg)](LICENSE)

**Frienda Tracker Mod** est un mod *side-server* (installé uniquement sur le serveur Minecraft) développé pour capturer les statistiques des joueurs en temps réel et les synchroniser de manière asynchrone avec une base de données **Supabase**.

Ce mod alimente directement le dashboard web **[Frienda Tracker Web](https://frienda-tracker.vercel.app)**

Lien de téléchargement vers curseoforge : https://www.curseforge.com/minecraft/mc-mods/frienda-tracker

---

## ✨ Fonctionnalités

* ⏱️ **Tracking de session & présence :** Met à jour le statut `is_online` (true/false), la date de dernière connexion (`last_seen`) et le temps de jeu total.
* ⚔️ **Combat & Survie :** Capture du nombre de kills (PvP et mobs) et du nombre de morts.
* 🏃 **Exploration & Progression :** Enregistrement de la distance parcourue (marche, vol, bateau, cheval), des blocs cassés et posés.
* ⚡ **Performance zéro lag :** Synchronisation HTTP asynchrone (Non-blocking I/O) pour éviter tout ralentissement de la boucle principale du serveur (TPS à 20 constant).
* 📅 **Historique quotidien :** Génération automatique de snapshots quotidiens pour alimenter les graphiques d'évolution dans le temps sur le site web.

---

## 📦 Prérequis

- **Java 17** ou supérieur.
- Un serveur Minecraft compatible (**Fabric** / **Forge** / **Paper** selon la version compilée).
- Un projet **Supabase** actif (avec la clé d'API et l'URL du projet).

---

## 🚀 Installation

1. Télécharge le dernier fichier `.jar` depuis la section [Releases](../../releases) ou sur **[curseforge](https://www.curseforge.com/minecraft/mc-mods/frienda-tracker)**.
2. Place le fichier `.jar` dans le dossier `mods/` (ou `plugins/`) de ton serveur Minecraft.
3. Démarre le serveur une première fois pour générer le fichier de configuration `config/frienda_tracker.json`.
4. Éteins le serveur, complète le fichier de configuration avec tes identifiants Supabase, puis redémarre.

---

## 📄 Licence

Ce projet est sous licence **All Rights Reserved (Tous droits réservés)**.  
Toute reproduction, modification ou redistribution sans autorisation préalable est interdite.
