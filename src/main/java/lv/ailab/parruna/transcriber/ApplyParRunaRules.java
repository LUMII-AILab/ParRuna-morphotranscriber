package lv.ailab.parruna.transcriber;

import lv.semti.morphology.analyzer.Wordform;
import lv.semti.morphology.attributes.AttributeNames;
import lv.semti.morphology.lexicon.StemType;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class ApplyParRunaRules {
    private static String rules_file = "/parruna/rules.csv";
    private static String metas_file = "/parruna/metas.csv";
    private static String lvmfa_metas_file = "/parruna/lvmfa_metas.csv";
    private final List<ParrunaRules> rules;
    private final List<ParrunaMetas> metas;
    private final List<ParrunaMetas> lvmfa_metas;

    public ApplyParRunaRules() {
        this.lvmfa_metas = loadMetas(lvmfa_metas_file);
        this.metas = loadMetas(metas_file);
        this.rules = loadRules(rules_file);
    }


    public String generateWordformPronunciation(Wordform wf, String lemma_root_pronunciation) {
        // Lemma_root_pronunciation is in LVMFA

        // FIXME: Figure out how to limit the application of rules only onto
        //  non-root and modified root text.
        // TODO: First apply the special rules

        lemma_root_pronunciation = applyMijas(wf, lemma_root_pronunciation);
        lemma_root_pronunciation = applySpecialRules(wf, lemma_root_pronunciation);

        // TODO: Figure out how to apply ParRuna rules partially to the word
        //  Wordform changes can affect the root pronunciation as well


        // FIXME: This assumes root doesn't get changed
        // FIXME: This assumes root doesn't change consonant length,
        //      kase [kas:|e] -> kasē [kas|ē]
        //      maks [mak|s] -> maki [mak:|i]
        // FIXME: This assumes no prefixes, cf. visātrākais

        String ending_pronunciation = applyRulesToEnding(wf.getEnding().getEnding());
        // FIXME: This should take : and \ into account
        //   tbf, \ only is in 3+ syllable words and the mija boundry should impact this
        String lemma_wf_pronunciation = lemma_root_pronunciation + ending_pronunciation;
        lemma_wf_pronunciation = applyPhoneticMijas(lemma_wf_pronunciation);

        // TODO: After applyPhoneticMijas reevaluate
        return lemma_wf_pronunciation;
    }


    private List<ParrunaRules> loadRules(String filename) {
        List<ParrunaRules> rules = new ArrayList<>();

        try {
            InputStream input = ApplyParRunaRules.class.getResourceAsStream(filename);

            if (input == null) {
                throw new IOException("Could not find data.csv in resources");
            }

            CSVReader csv = new CSVReader(new InputStreamReader(input));
            csv.setTextQualifier('"');
            csv.setSeparator(',');

            csv.nextLine();
            String[] titles = csv.getTitles();

            String[] dataRow;
            String pattern_base = "(?<=(%s))(%s)(?=(%s))";

            while((dataRow = csv.nextLine()) != null){
                // TODO: Filter out the rules with tag/lemma conditions
                if (!Objects.equals(dataRow[4], "") || !Objects.equals(dataRow[5], "")) continue;

                String lookBehind = applyMetas(dataRow[0]);
                String coreMatch = dataRow[1];
                String lookAhead = applyMetas(dataRow[2]);
                String coreReplace = dataRow[3];

                ParrunaRules r = new ParrunaRules(lookBehind, coreMatch, lookAhead, coreReplace);
                rules.add(r);
            }
            csv.close();

        } catch (IOException e) {
            System.out.println("Error reading file" + e);
        }

        rules.sort(Comparator.comparingInt(ParrunaRules::getReplace_len).reversed());

        return rules;
    }


    private List<ParrunaMetas> loadMetas(String filename) {
        List<ParrunaMetas> metas = new ArrayList<>();

        try {
            InputStream input = ApplyParRunaRules.class.getResourceAsStream(filename);

            if (input == null) {
                throw new IOException("Could not find data.csv in resources");
            }

            CSVReader csv = new CSVReader(new InputStreamReader(input));
            csv.setTextQualifier('"');
            csv.setSeparator(',');

            csv.nextLine();
            String[] titles = csv.getTitles();

            String[] dataRow;

            while((dataRow = csv.nextLine()) != null){
                ParrunaMetas m = new ParrunaMetas(dataRow[1], dataRow[2]);
                metas.add(m);
            }

            csv.close();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return metas;
    }


    public String applyRules(String base) {
        // FIXME: The reason why this doesn't work is because the (<klase>)
        //  defined custom classes are not being converted to their Regex expressions
        StringBuilder sb = new StringBuilder(base);

        int pos = sb.length() - 1;
        while (pos >= 0) {
            boolean replaced = false;

            for (ParrunaRules rule : this.rules) {
                Matcher matcher = rule.getPattern().matcher(sb);

                int matchStart = -1;
                int matchEnd = -1;
                // Find matches that end at or before pos + 1
                while (matcher.find() && matcher.end() <= pos + 1) {
                    if (matcher.end() == pos + 1) {
                        matchStart = matcher.start();
                        matchEnd = matcher.end();
                    }
                }

                if (matchStart >= 0) {
//                    System.out.println(sb.substring(matchStart, matchEnd)+" -> "+rule.getReplace_value());
                    sb.replace(matchStart, matchEnd, rule.getReplace_value());
                    pos = matchStart - 1;
                    replaced = true;
                    break;
                }
            }
            if (!replaced) {
                pos--;
            }
        }
        return sb.toString();
    }


    private String applyMetas(String base) {
        StringBuilder sb = new StringBuilder(base);

        for (ParrunaMetas meta: this.metas) {
            Pattern pattern = Pattern.compile("<"+meta.getMetaName()+">");
            Matcher matcher = pattern.matcher(sb);

            int matchStart = -1;
            int matchEnd = -1;

            while (matcher.find()) {
                matchStart = matcher.start();
                matchEnd = matcher.end();

                if (matchStart >= 0) {
                    sb.replace(matchStart, matchEnd, meta.getMetaPattern());
                }
            }
        }
        return sb.toString();
    }


    private String applyMetas(String base, List<ParrunaMetas> metas) {
        for (ParrunaMetas meta : metas) {
            base = base.replace(
                "<" + meta.getMetaName() + ">",
                meta.getMetaPattern()
            );
        }
        return base;
    }


    private String getNaiveOrthography(String base) {
        StringBuilder sb = new StringBuilder(base);
        return sb.toString();
    }


    public String applyRulesToEnding(String ending) {
        // FIXME: Quick hacky way to ensure that string doesn't get interpreted as
        //  being at the start of a word for rules application purposes.
        String sample = applyRules("hhh"+ending);
        sample = sample.replace("h", "");
        return sample;
    }

    public String generateRootPronunciation(String lemma, String lemma_root, String lemma_pronunciation) {
        // Lemma - orthographic spelling of lemma
        // Lemma_root - orthographic spelling of lemma root
        // lemma_pronunciation - LVMFA spelling of lemma

        // List of changes that the ending may do to the root:
        // 1) Voicing, devoicing - must be extra careful as the changes here cascade back
        // 2) Partial vocalization - i^, u^
        // 3) Assimilation - zs, žs, ss, šs, ds, džs, cs, ts, čs

        StringBuilder lexeme_root_pronunciation;

         // Ja nav nekādas galotnes, tad lemmas izruna ir arī saknes izruna
        if (lemma.length() == lemma_root.length()) {
            return lemma_pronunciation;
        }

        String lexeme_ending = lemma.substring(lemma_root.length());
        if (lemma_pronunciation.endsWith(lexeme_ending)) {
            // Ja galotnes izruna jau ir tieši tāda pati fonētiskā pierakstā, tad vnk noņemam to
            // -s, -š, -t
            lexeme_root_pronunciation = new StringBuilder(lemma_pronunciation.substring(0, lemma_pronunciation.length() - lexeme_ending.length()));
        } else {
            // TODO: Pārbaudīt vai strādā visa veida galotnēm ar specsimboliem
            //  -u_ot, -ē=t, -ax
            String sample = applyRulesToEnding(lexeme_ending);

            String regex = sample.chars()
                    .mapToObj(c -> Pattern.quote(String.valueOf((char) c)))
                    .collect(Collectors.joining("[qx_=\\\\]*")) + "$";

            lexeme_root_pronunciation = new StringBuilder(lemma_pronunciation.replaceAll(regex, ""));
        }

        // 3) Assimilation - zs, žs, ss, šs, ds, džs, cs, ts, čs
        Matcher ts_ds_matcher = Pattern.compile(".*([td])s").matcher(lemma);
        if (lemma.matches(".*(dz|dž|c|č|z|ž|s|š)s")) {
            if (lexeme_root_pronunciation.toString().matches(".*[:s\\\\]")) {
                lexeme_root_pronunciation.setLength(lexeme_root_pronunciation.length() - 1);
            }
        } else if (ts_ds_matcher.matches()) {
            if (ts_ds_matcher.group(1).equals("t")) {
                lexeme_root_pronunciation.setLength(lexeme_root_pronunciation.length() - 1);
                lexeme_root_pronunciation.append('t');
            } else if (ts_ds_matcher.group(1).equals("d")) {
                lexeme_root_pronunciation.setLength(lexeme_root_pronunciation.length() - 1);
                lexeme_root_pronunciation.append('d');
            }
        }

        // FIXME: It kā risinājums ar _ pielikšanu metas.csv failā strādā, bet tas nav īsti glīti
        //   vajadzētu tā kā nodalīt atsevišķi ortogrāfiski pierakstītās skaņas un LVMLA formātā.
        // 1) Voicing, devoicing - must be extra careful as the changes here cascade back
        List<String> voiced_c = List.of(applyMetas("<balsīgi_līdzsk>", lvmfa_metas).replace("?", "").split("\\|"));
        List<String> unvoiced_c = List.of(applyMetas("<nebalsīgi_līdzsk>", lvmfa_metas).split("\\|"));

        if (lemma.matches(applyMetas(".*(<nebalsīgi_līdzsk>)$"))) {
            if (lemma_root.matches(applyMetas(".*(<balsīgi_līdzsk>)$"))) {
                Matcher unvoiced_matcher = Pattern.compile(applyMetas("(<nebalsīgi_līdzsk>)+(<balsīgi_līdzsk>)?$", lvmfa_metas)).matcher(lexeme_root_pronunciation);
                if (unvoiced_matcher.find()) {
                    int start = unvoiced_matcher.start();
                    for (int i = start; i < lexeme_root_pronunciation.length(); i++) {
                        String ch = String.valueOf(lexeme_root_pronunciation.charAt(i));
                        int pos = unvoiced_c.indexOf(ch);
                        if (pos != -1 && !ch.equals("f")) {
                            lexeme_root_pronunciation.replace(i, i + 1, voiced_c.get(pos));
                        }
                    }
                }
            }
        } else if (lemma.matches(applyMetas(".*(<balsīgi_līdzsk>)$"))) {
            if (lemma_root.matches(applyMetas(".*(<nebalsīgi_līdzsk>)$"))) {
                // TODO: Nezinu, vai šādi gadījumi maz ir?
            }
        }

        // 2) Partial vocalization - i^, u^
        if (lemma.matches(applyMetas(".*(j|v)(<līdzskaņi>)$"))) {
            if (lemma_root.matches(".*([jv])$")) {
                Matcher i_u_matcher = Pattern.compile("([iu])\\^$").matcher(lexeme_root_pronunciation);
                if (i_u_matcher.find()) {
                    int start = i_u_matcher.start();

                    if (i_u_matcher.group(1).equals("i")) {
                        lexeme_root_pronunciation.replace(start, lexeme_root_pronunciation.length(), "j");
                    } else if (i_u_matcher.group(1).equals("u")) {
                        lexeme_root_pronunciation.replace(start, lexeme_root_pronunciation.length(), "v");
                    }
                }
            }
        }
        return lexeme_root_pronunciation.toString();
    }


    // TODO : iter over all possible Mija values to ensure that none are super weird that would break this code...
    //   i mean there prob are such words :<
    private String applyMijas(Wordform wf, String phonetic_root) {
        //


        // phonetic_root = lūqzn
        // phonetic_root = lasīw, las

        String a1 = wf.lexeme.getStem(StemType.valueOf("STEM1"));

        String ending = wf.getEnding().getEnding();
        String a2 = wf.getToken().substring(0, wf.getToken().length()-ending.length());


        int i = 0;
        int minLength = Math.min(a1.length(), a2.length());

        while (i < minLength && a1.charAt(i) == a2.charAt(i)) {
            i++;
        }

        String ending1 = a1.substring(i);
        String ending2 = a2.substring(i);

        String ending1_phonetic = applyRulesToEnding(ending1);
        if (phonetic_root.replaceAll("[=q]", "").endsWith(ending1_phonetic)) {
            List<String> root_phonemes = tokenizeLVMFA(phonetic_root);
            List<String> ending_phonemes = tokenizeLVMFA(ending1_phonetic);
            phonetic_root = root_phonemes.stream().limit(root_phonemes.size()-ending_phonemes.size()).collect(Collectors.joining());
//            phonetic_root = phonetic_root.substring(0, phonetic_root.length()-ending1_phonetic.length());
            phonetic_root += applyRulesToEnding(ending2);
        }

        // TODO: Apply also phonetic Mijas, that are ending independent
        //   piem

        StringBuilder aleph = new StringBuilder(phonetic_root);
        // 0) Consonant lengthening/delengthening
        Matcher length_matcher = Pattern.compile(applyMetas("(<līdzskaņi>){0,3}(<īsie_patsk>)(c|č|k|ķ|p|s|š|t):", lvmfa_metas)).matcher(phonetic_root);
        if (length_matcher.find()) {
            aleph.setLength(aleph.length()-1);
        }
        phonetic_root = aleph.toString();
        return phonetic_root;
    }


    /**
     * Tokenize LVMFA notation by phoneme
     */
    private List<String> tokenizeLVMFA(String lvmfa) {
        List<String> phonemes = new ArrayList<String>();
        Pattern p = Pattern.compile("(?:._.|.)[q=x:\\\\^]*");
        Matcher m = p.matcher(lvmfa);
        while (m.find()) {
            phonemes.add(m.group());
        }
        return phonemes;
    }


    private String applyPhoneticMijas(String phonetic_wordform) {
        // phonetic_wordform - LVMFA notation
        //  concatinated lemma root pronunciation and rules-based phonetic transcription of ending
        //  apply mijas that are positional and phonetic

        StringBuilder aleph = new StringBuilder(phonetic_wordform);

        Matcher length_matcher = Pattern.compile(applyMetas("(?:\"|^)((?:<līdzskaņi>){0,3})(<īsie_patsk>)(c|č|k|ķ|p|s|š|t)((?:<īsie_patsk>)x?[ts]?)", lvmfa_metas)).matcher(phonetic_wordform);
        if (length_matcher.find()) {
            aleph = new StringBuilder(length_matcher.group(1) + length_matcher.group(2) + length_matcher.group(3) + ":" + length_matcher.group(4));
        }

        // 2) Partial vocalization - i^, u^
        Matcher j_v_matcher = Pattern.compile(applyMetas("([jv])(?=(<līdzskaņi>)$)", lvmfa_metas)).matcher(aleph);
        if (j_v_matcher.find()) {
            if (j_v_matcher.group(1).equals("j")) {
                aleph = new StringBuilder(j_v_matcher.replaceAll("i^"));
            } else if (j_v_matcher.group(1).equals("v")) {
                aleph = new StringBuilder(j_v_matcher.replaceAll("u^"));
            }
        }

        // 1) Voicing, devoicing - must be extra careful as the changes here cascade back
        List<String> voiced_c = List.of(applyMetas("<balsīgi_līdzsk>", lvmfa_metas).replace("?", "").split("\\|"));
        List<String> unvoiced_c = List.of(applyMetas("<nebalsīgi_līdzsk>", lvmfa_metas).split("\\|"));

        Matcher unvoiced_matcher = Pattern.compile(applyMetas("(<balsīgi_līdzsk>)+(<nebalsīgi_līdzsk>)$", lvmfa_metas)).matcher(phonetic_wordform);
        Matcher voiced_matcher = Pattern.compile(applyMetas("(<nebalsīgi_līdzsk>)+(<balsīgi_līdzsk>)$", lvmfa_metas)).matcher(phonetic_wordform);

        if (unvoiced_matcher.find()) {
            int start = unvoiced_matcher.start();
            for (int i = start; i < phonetic_wordform.length(); i++) {
                String ch = String.valueOf(phonetic_wordform.charAt(i));
                int pos = voiced_c.indexOf(ch);
                if (pos != -1 && !ch.equals("f")) {
                    aleph.replace(i, i + 1, unvoiced_c.get(pos));
                }
            }
        } else if (voiced_matcher.find()) {
            // TODO: Nezinu, vai šādi gadījumi maz ir?
        }

        // 3) Assimilation - zs, žs, ss, šs, ds, džs, cs, ts, čs
        Matcher ts_ds_matcher = Pattern.compile("([td])s$").matcher(aleph);
        Matcher other_s_matcher = Pattern.compile("(dz|dž|c|č|z|ž|s|š)s$").matcher(aleph);
        if (other_s_matcher.find()) {
            if (other_s_matcher.group(1).matches("(dž|č)")) {
                aleph.replace(other_s_matcher.start(), aleph.length(), "čs");
            } else if (other_s_matcher.group(1).matches("(dz|c)")) {
                aleph.replace(other_s_matcher.start(), aleph.length(), "cs");
            } else if (other_s_matcher.group(1).matches("[žš]")) {
                aleph.replace(other_s_matcher.start(), aleph.length(), "š:");
            } else if (other_s_matcher.group(1).matches("[zs]")) {
                aleph.replace(other_s_matcher.start(), aleph.length(), "s:");
            }
        } else if (ts_ds_matcher.find()) {
            aleph.replace(aleph.length()-2, aleph.length(), "c");
        }

        return aleph.toString();
    }


    private String applySpecialRules(Wordform wf, String pronunciation) {
        // TODO: Šeit nevajag likumus, kas attiecas uz saknes izrunu, ja tā nemainās viscaur vārdformām
        // Uzsvara likums vispārākās pakāpes īpašības vārdiem
        if (wf.isMatchingStrong(AttributeNames.i_PartOfSpeech, AttributeNames.v_Adjective) &&
            wf.isMatchingStrong(AttributeNames.i_Degree, AttributeNames.v_Superlative)) {

        }
        // Uzsvara likums vispārākās pakāpes apstākļa vārdiem
        if (wf.isMatchingStrong(AttributeNames.i_PartOfSpeech, AttributeNames.v_Adverb) &&
                wf.isMatchingStrong(AttributeNames.i_Degree, AttributeNames.v_Superlative)) {
            // vis... -> %vis"...
        }
        // nestu, vestu, celtu, meklētu, smeltu, šķeltu, šķeltos u.c. --> darbības vārdu vēlējuma izteiksmes formas
        // mīlētu, vēlētu, vēlētos, zīmētu, zīmētos, sēdētu u.c. --> darbības vārdu vēlējuma izteiksmes formas
        if (wf.isMatchingStrong(AttributeNames.i_PartOfSpeech, AttributeNames.v_Verb) &&
                wf.isMatchingStrong(AttributeNames.i_Mood, AttributeNames.v_Conditional)) {
            // Šeit notiek /e/ mija uz /E/, un /ē/ mija uz /Ē/

        }
        // It kā šie likumi neattiecas uz {"lemt", "vemt", "liet", "riet", "smiet"}
        // Bet man šķiet, ka tas nav gluži pareizi
        // TODO: Lokāmais darāmās kārtas pagātnes divdabis ar galotni -is, izskaņu -usi
        // TODO: Lokāmais ciešamās kārtas tagadnes divdabis ar izskaņu -ams, -ama
        // TODO: Lokāmais ciešamās kārtas pagātnes divdabis ar izskaņu -ts, -ta
        // TODO: Daļēji lokāms divdabis ar izskaņu -dams, -dama

        return pronunciation;
    }

}
