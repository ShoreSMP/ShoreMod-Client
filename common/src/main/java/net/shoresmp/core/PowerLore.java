package net.shoresmp.core;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** Reads only explicit ability cues that the server already displays to the item owner. */
public final class PowerLore {
    private static final Pattern FORMATTING=Pattern.compile("(?i)§[0-9a-fk-orx]");
    private static final Pattern START=Pattern.compile("^[^\\p{L}\\p{N}]{0,12}");
    private static final Pattern WAIT=Pattern.compile("(?i)\\bcooldown\\s*:?\\s*(\\d{1,6}(?:\\.\\d{1,2})?\\s*(?:seconds?|secs?|s|minutes?|mins?|m|hours?|hrs?|h)\\b)");
    private static final String GESTURE="(?:sneak|shift)\\s*(?:\\+\\s*|and\\s+)?(?:right|left)[ -]?click|(?:right|left)[ -]?click|on (?:melee )?hit|swap(?: hands)?|when hit";
    private static final Pattern LABEL=Pattern.compile("(?i)^(?:power|ability)\\s*(?:\\(("+GESTURE+")\\))?\\s*[:–—-]\\s*(.+)$");
    private static final Pattern INPUT=Pattern.compile("(?i)^("+GESTURE+")(?:\\s*[:–—-]\\s*|\\s+to\\s+|,?\\s+then\\s+)(.+)$");

    private PowerLore() {}
    public record Details(String trigger,String description,String listedCooldown) {}

    public static Details find(List<String> lore) {
        if (lore == null) return null;
        String gesture="", ability="", wait="";
        boolean explicitPower=false,continuation=false;
        for (int i=0;i<Math.min(48,lore.size());i++) {
            String raw=lore.get(i);
            if (raw==null || raw.length()>384) continue;
            String line=START.matcher(FORMATTING.matcher(raw).replaceAll("").strip()).replaceFirst("");
            var cooldown=WAIT.matcher(line);
            boolean isCooldown=cooldown.find();
            if(wait.isEmpty()&&isCooldown) wait=cooldown.group(1).strip();
            var label=LABEL.matcher(line);
            if(label.matches()) {
                explicitPower=true;
                if(ability.isEmpty()) {ability=label.group(2).strip();continuation=ability.endsWith(",");}
                if(gesture.isEmpty()&&label.group(1)!=null) gesture=label.group(1);
                continue;
            }
            var input=INPUT.matcher(line);
            if(input.matches()) {
                if(gesture.isEmpty()) gesture=input.group(1);
                if(ability.isEmpty()) {ability=input.group(2).strip();continuation=ability.endsWith(",");}
            } else if(continuation && !isCooldown && line.length()>0 && Character.isLetter(line.charAt(0)) && !line.contains(":")) {
                ability+=" "+line;continuation=false;
            } else {
                continuation=false;
            }
        }
        if (ability.isEmpty() || (!explicitPower && wait.isEmpty())) return null;
        if (!gesture.isEmpty()) gesture=normalizeTrigger(gesture);
        return new Details(gesture,shorten(ability,180),wait);
    }

    private static String normalizeTrigger(String trigger) {
        String s=trigger.toLowerCase(Locale.ROOT).replaceAll("right ?click","right-click").replaceAll("left ?click","left-click");
        return Character.toUpperCase(s.charAt(0))+s.substring(1);
    }

    public static String shorten(String text,int max) {
        String clean=text.strip();
        int points=clean.codePointCount(0,clean.length());
        return points<=max?clean:clean.substring(0,clean.offsetByCodePoints(0,max-1))+"…";
    }

    public static int cooldownSeconds(int durationTicks,float remainingFraction) {
        if (durationTicks<=0 || !(remainingFraction>0) || !Float.isFinite(remainingFraction)) return 0;
        // The client gives a ratio derived from whole ticks. Recover the whole ticks first
        // rather than rounding a float like 20.000002 ticks up to an extra second.
        int ticks=Math.max(1,Math.round(Math.min(1,remainingFraction)*durationTicks));
        return 1+(ticks-1)/20;
    }
}
