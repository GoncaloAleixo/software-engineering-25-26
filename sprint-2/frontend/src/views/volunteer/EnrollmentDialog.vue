<template>
  <v-dialog v-model="dialog" persistent width="800">
    <v-card>
      <v-card-title>
        <span class="headline">
          {{
            editEnrollment && editEnrollment.id === null
              ? 'New Application'
              : 'Edit Application'
          }}
        </span>
      </v-card-title>
      <v-card-text>
        <v-form ref="form" lazy-validation>
          <v-row>
            <v-col cols="12">
              <v-textarea
                label="*Motivation"
                :rules="[(v) => !!v || 'Motivation is required']"
                required
                v-model="editEnrollment.motivation"
                data-cy="motivationInput"
                auto-grow
                rows="1"
              ></v-textarea>
            </v-col>
            <v-col cols="12" v-if="isCreateMode">
              <v-select
                label="*Shifts"
                :items="shiftOptions"
                item-text="label"
                item-value="id"
                :rules="[
                  (v) =>
                    hasSelectedShifts(v) || 'At least one shift is required',
                  (v) =>
                    noOverlappingSelectedShifts(v) ||
                    'Selected shifts cannot have overlapping time periods',
                ]"
                required
                multiple
                chips
                v-model="editEnrollment.shiftIds"
                data-cy="shiftSelect"
              ></v-select>
              <div
                v-if="
                  hasSelectedShifts(editEnrollment.shiftIds) &&
                  !noOverlappingSelectedShifts(editEnrollment.shiftIds)
                "
                class="error--text text-caption mt-1"
                data-cy="overlapShiftsError"
              >
                Selected shifts cannot have overlapping time periods
              </div>
            </v-col>
          </v-row>
        </v-form>
      </v-card-text>
      <v-card-actions>
        <v-spacer></v-spacer>
        <v-btn
          color="blue-darken-1"
          variant="text"
          @click="$emit('close-enrollment-dialog')"
        >
          Close
        </v-btn>
        <v-btn
          v-if="canSave"
          color="blue-darken-1"
          variant="text"
          @click="updateEnrollment"
          data-cy="saveEnrollment"
        >
          Save
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>
<script lang="ts">
import { Vue, Component, Prop, Model } from 'vue-property-decorator';
import RemoteServices from '@/services/RemoteServices';
import { ISOtoString } from '@/services/ConvertDateService';
import Enrollment from '@/models/enrollment/Enrollment';
import Activity from '@/models/activity/Activity';
import Shift from '@/models/shift/Shift';

@Component({
  methods: { ISOtoString },
})
export default class EnrollmentDialog extends Vue {
  @Model('dialog', Boolean) dialog!: boolean;
  @Prop({ type: Enrollment, required: true }) readonly enrollment!: Enrollment;
  @Prop({ type: Activity, required: false, default: null })
  readonly activity!: Activity | null;

  editEnrollment: Enrollment = new Enrollment();

  async created() {
    this.editEnrollment = new Enrollment(this.enrollment);
    if (!this.editEnrollment.shiftIds) {
      this.editEnrollment.shiftIds = [];
    }
  }

  get isCreateMode(): boolean {
    return this.editEnrollment.id === null;
  }

  get shiftOptions(): { id: number; label: string }[] {
    if (!this.activity || !this.activity.shifts) return [];

    return this.activity.shifts.map((shift: Shift) => ({
      id: shift.id as number,
      label:
        `${shift.location} | ` +
        `${shift.formattedStartTime} - ${shift.formattedEndTime}`,
    }));
  }

  hasSelectedShifts(value: number[] | null | undefined): boolean {
    return !!value && value.length > 0;
  }

  noOverlappingSelectedShifts(value: number[] | null | undefined): boolean {
    if (!value || value.length < 2 || !this.activity || !this.activity.shifts) {
      return true;
    }

    const selectedShifts = this.activity.shifts.filter(
      (shift) => shift.id !== null && value.includes(shift.id),
    );

    for (let i = 0; i < selectedShifts.length; i++) {
      for (let j = i + 1; j < selectedShifts.length; j++) {
        if (this.overlaps(selectedShifts[i], selectedShifts[j])) {
          return false;
        }
      }
    }

    return true;
  }

  overlaps(shift1: Shift, shift2: Shift): boolean {
    return (
      new Date(shift1.startTime).getTime() <
        new Date(shift2.endTime).getTime() &&
      new Date(shift2.startTime).getTime() < new Date(shift1.endTime).getTime()
    );
  }

  get canSave(): boolean {
    return (
      !!this.editEnrollment.motivation &&
      this.editEnrollment.motivation.length >= 10 &&
      (!this.isCreateMode ||
        (this.hasSelectedShifts(this.editEnrollment.shiftIds) &&
          this.noOverlappingSelectedShifts(this.editEnrollment.shiftIds)))
    );
  }

  async updateEnrollment() {
    //editar
    if (
      this.editEnrollment.id !== null &&
      (this.$refs.form as Vue & { validate: () => boolean }).validate()
    ) {
      try {
        const result = await RemoteServices.editEnrollment(
          this.editEnrollment.id,
          this.editEnrollment,
        );
        this.$emit('update-enrollment', result);
      } catch (error) {
        await this.$store.dispatch('error', error);
      }
    }
    //criar
    else if (
      this.editEnrollment.activityId !== null &&
      (this.$refs.form as Vue & { validate: () => boolean }).validate()
    ) {
      try {
        const result = await RemoteServices.createEnrollment(
          this.editEnrollment,
        );
        this.$emit('save-enrollment', result);
      } catch (error) {
        await this.$store.dispatch('error', error);
      }
    }
  }
}
</script>

<style scoped lang="scss"></style>
