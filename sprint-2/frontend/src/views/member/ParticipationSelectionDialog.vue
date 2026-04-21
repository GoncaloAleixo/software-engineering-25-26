<template>
  <v-dialog v-model="dialog" persistent width="800">
    <v-card>
      <v-card-title>
        <span class="headline">
          {{
            editParticipation && editParticipation.id === null
              ? 'Create Participation'
              : 'Your Rating'
          }}
        </span>
      </v-card-title>
      <v-card-text>
        <v-form ref="form" lazy-validation>
          <v-row>
            <v-col cols="12" v-if="isCreateMode">
              <v-select
                label="*Shift"
                :items="availableShiftOptions"
                item-text="label"
                item-value="id"
                :rules="[(v) => !!v || 'Shift is required']"
                required
                v-model="editParticipation.shiftId"
                data-cy="participationShiftSelect"
              ></v-select>
            </v-col>
            <v-col cols="12" class="d-flex align-center">
              <v-text-field
                label="Rating"
                :rules="[(v) => isNumberValid(v) || 'Rating between 1 and 5']"
                v-model="editParticipation.memberRating"
                data-cy="participantsNumberInput"
              ></v-text-field>
            </v-col>
            <v-col cols="12">
              <v-textarea
                label="Review"
                v-model="editParticipation.memberReview"
                :rules="[
                  (v) =>
                    isReviewLengthValid(v) ||
                    'Review must have between 10 and 100 characters',
                ]"
                data-cy="participantsReviewInput"
                auto-grow
                rows="1"
              ></v-textarea>
            </v-col>
          </v-row>
        </v-form>
      </v-card-text>
      <v-card-actions>
        <v-spacer></v-spacer>
        <v-btn
          color="primary"
          dark
          variant="text"
          @click="$emit('close-participation-dialog')"
        >
          Close
        </v-btn>
        <v-btn
          v-if="isReviewValid && isRatingValid && isShiftValid"
          color="primary"
          dark
          variant="text"
          @click="createUpdateParticipation"
          data-cy="createParticipation"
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
import Participation from '@/models/participation/Participation';
import Enrollment from '@/models/enrollment/Enrollment';
import Shift from '@/models/shift/Shift';
import Activity from '@/models/activity/Activity';

@Component({
  methods: { ISOtoString },
})
export default class ParticipationSelectionDialog extends Vue {
  @Model('dialog', Boolean) dialog!: boolean;
  @Prop({ type: Participation, required: true })
  readonly participation!: Participation;
  @Prop({ type: Enrollment, required: true })
  readonly enrollment!: Enrollment;
  @Prop({ type: Array, required: true })
  readonly participations!: Participation[];

  editParticipation: Participation = new Participation();
  activityShifts: Shift[] = [];

  async created() {
    this.editParticipation = new Participation(this.participation);
    const activity = this.$store.getters.getActivity as Activity | null;
    this.activityShifts = activity?.shifts ?? [];
  }

  get isCreateMode(): boolean {
    return this.editParticipation.id === null;
  }

  get availableShiftOptions(): { id: number; label: string }[] {
    const enrollmentShiftIds = this.enrollment.shiftIds ?? [];
    return this.activityShifts
      .filter(
        (shift) =>
          shift.id !== null &&
          enrollmentShiftIds.includes(shift.id) &&
          this.shiftHasVacancy(shift.id),
      )
      .map((shift) => ({
        id: shift.id as number,
        label:
          `${shift.location} | ` +
          `${shift.formattedStartTime} - ${shift.formattedEndTime}`,
      }));
  }

  get isReviewValid(): boolean {
    return this.isReviewLengthValid(this.editParticipation.memberReview);
  }

  get isRatingValid(): boolean {
    return (
      !this.editParticipation.memberRating ||
      (this.editParticipation.memberRating >= 1 &&
        this.editParticipation.memberRating <= 5)
    );
  }

  get isShiftValid(): boolean {
    return (
      !this.isCreateMode ||
      (this.editParticipation.shiftId !== null &&
        this.shiftHasVacancy(this.editParticipation.shiftId))
    );
  }

  isNumberValid(value: any) {
    if (value === null || value === undefined || value === '') return true;
    if (!/^\d+$/.test(value)) return false;
    const parsedValue = parseInt(value);
    return parsedValue >= 1 && parsedValue <= 5;
  }

  isReviewLengthValid(value: any): boolean {
    if (value === null || value === undefined || value === '') return true;
    return value.length >= 10 && value.length < 100;
  }

  shiftHasVacancy(shiftId: number): boolean {
    const shift = this.activityShifts.find(
      (currentShift) => currentShift.id === shiftId,
    );
    if (!shift) return false;
    const participantsInShift = this.participations.filter(
      (participation) => participation.shiftId === shiftId,
    ).length;
    return participantsInShift < shift.participantsLimit;
  }

  async createUpdateParticipation() {
    if ((this.$refs.form as Vue & { validate: () => boolean }).validate()) {
      try {
        const result =
          this.editParticipation.id !== null
            ? await RemoteServices.updateParticipationMember(
                this.editParticipation.id,
                this.editParticipation,
              )
            : this.enrollment.id !== null &&
                this.editParticipation.shiftId !== null
              ? await RemoteServices.createParticipation(
                  this.editParticipation.shiftId,
                  this.enrollment.id,
                  this.editParticipation,
                )
              : null;

        if (result == null) return;

        this.$emit('save-participation', result);
        this.$emit('close-participation-dialog');
      } catch (error) {
        await this.$store.dispatch('error', error);
      }
    }
  }
}
</script>

<style scoped lang="scss"></style>
