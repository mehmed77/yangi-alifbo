#!/bin/sh
# Lug'at, til modeli va filtrni qayta yaratadi. Manbalar papkasi: $1 (GitHub'dan klonlangan repolar)
set -e
cd "$(dirname "$0")"
W=${1:?"manbalar papkasi kerak"}
A=../app/src/main/assets
C="$W/elmurod1202_Uzbek-Corpus-Sample/uzbek_corpus.txt $W/elmurod1202_uzbek-sentiment-analysis/Datasets/UZ_positive.txt $W/elmurod1202_uzbek-sentiment-analysis/Datasets/UZ_negative.txt $W/tahrirchi_uzlib/data/processed.csv seed_phrases.txt*30"
python3 build_dict.py "$W/u2b3k_uz-hunspell/uz_UZ.dic" $A/uz_words.txt $C
python3 build_ngrams.py $A/uz_words.txt $A/uz_ngrams.txt $C
python3 build_blocklist.py blocklist_src.txt $A/blocklist.txt $A/uz_words.txt
# 1.6.0 F1: qo'shimchalar zanjiri jadvali — lug'atdan hosila (lug'at o'zgarsa qayta quriladi; SuffixesTest sha256 ni tekshiradi)
python3 build_suffixes.py $A/uz_words.txt $A/uz_suffixes.txt
