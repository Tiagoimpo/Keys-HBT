#include <fluidsynth.h>

extern "C" bool keyshbt_fluidsynth_probe() {
    fluid_settings_t* settings = new_fluid_settings();
    if (settings == nullptr) return false;

    fluid_settings_setnum(settings, "synth.sample-rate", 48000.0);
    fluid_settings_setint(settings, "synth.polyphony", 64);

    fluid_synth_t* synth = new_fluid_synth(settings);
    if (synth == nullptr) {
        delete_fluid_settings(settings);
        return false;
    }

    delete_fluid_synth(synth);
    delete_fluid_settings(settings);
    return true;
}
