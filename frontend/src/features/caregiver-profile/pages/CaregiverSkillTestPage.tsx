// WF-N-04 Bài kiểm tra và đào tạo
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { caregiverApi } from '@/features/caregiver-profile/api/caregiverApi';
import { CaregiverPageFrame, CaregiverPanel } from '@/features/caregiver-profile/components/CaregiverPageFrame';
import { HcPrimaryButton } from '@/shared/ui/buttons/HcPrimaryButton';
import { HcRadioOption } from '@/shared/ui/inputs/HcRadioOption';
import { HcStatusBadge } from '@/shared/ui/display/HcStatusBadge';
import { HcErrorState } from '@/shared/ui/states/HcErrorState';
import { HcLoading } from '@/shared/ui/states/HcLoading';

type TestSummary = {
  testCode: string;
  version: number;
  questionCount: number;
  passingScore: number;
  timeLimitMinutes: number;
};
type TestQuestion = { id: string; topicCode: string; prompt: string; options: Array<{ id: string; label: string }> };
type TestSession = { sessionId: string; testCode: string; expiresAt: string; questions: TestQuestion[] };
type Result = { score: number; passed: boolean; retryAfter?: string; badges: string[] };
type InterviewSlot = { id: string; startsAt: string; endsAt: string; meetingUrl?: string; status: string };
type TrainingCourse = {
  courseCode: string;
  version: number;
  title: string;
  completed: boolean;
  lessons: Array<{
    id: string;
    title: string;
    contentType: string;
    content: string;
    completed: boolean;
    questions: Array<{ id: string; prompt: string; options: Array<{ id: string; label: string }> }>;
  }>;
};

export function CaregiverSkillTestPage() {
  const { t } = useTranslation();
  const testLabel = (code: string) => t(`caregiver.testTopics.${code}`, { defaultValue: code });
  const queryClient = useQueryClient();
  const [session, setSession] = useState<TestSession | null>(null);
  const [answers, setAnswers] = useState<Record<string, string>>({});
  const [result, setResult] = useState<Result | null>(null);
  const list = useQuery({
    queryKey: ['caregiver', 'tests'],
    queryFn: () => caregiverApi.get<TestSummary[]>('/api/v1/caregivers/tests'),
  });
  const training = useQuery({
    queryKey: ['caregiver', 'training'],
    queryFn: () => caregiverApi.get<TrainingCourse[]>('/api/v1/caregivers/training-courses'),
  });
  const slots = useQuery({
    queryKey: ['caregiver', 'interview-slots'],
    queryFn: () => caregiverApi.get<InterviewSlot[]>('/api/v1/caregivers/me/interview-slots'),
  });
  const bookInterview = useMutation({
    mutationFn: (slotId: string) => caregiverApi.post<InterviewSlot>('/api/v1/caregivers/me/interviews', { slotId }),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['caregiver', 'interview-slots'] }),
  });
  const start = useMutation({
    mutationFn: (code: string) =>
      caregiverApi.post<TestSession>(`/api/v1/caregivers/me/tests/${encodeURIComponent(code)}/sessions`),
    onSuccess: (data) => {
      setSession(data);
      setAnswers({});
      setResult(null);
    },
  });
  const submit = useMutation({
    mutationFn: () =>
      caregiverApi.post<Result>(
        `/api/v1/caregivers/me/tests/${encodeURIComponent(session!.testCode)}/attempts?sessionId=${session!.sessionId}`,
        { answers },
      ),
    onSuccess: (data) => {
      setResult(data);
      setSession(null);
      void queryClient.invalidateQueries({ queryKey: ['caregiver', 'tests'] });
    },
  });
  const completeLesson = useMutation({
    mutationFn: ({
      courseCode,
      lessonId,
      lessonAnswers,
    }: {
      courseCode: string;
      lessonId: string;
      lessonAnswers: Record<string, string>;
    }) =>
      caregiverApi.post<TrainingCourse>(
        `/api/v1/caregivers/me/training-courses/${encodeURIComponent(courseCode)}/lessons/${encodeURIComponent(lessonId)}/completion`,
        { answers: lessonAnswers },
      ),
    onSuccess: () => void queryClient.invalidateQueries({ queryKey: ['caregiver', 'training'] }),
  });
  const [trainingAnswers, setTrainingAnswers] = useState<Record<string, string>>({});

  if (list.isPending) return <HcLoading lines={5} />;
  if (list.isError) return <HcErrorState onRetry={() => void list.refetch()} />;
  return (
    <CaregiverPageFrame title={t('caregiver.testTitle')} subtitle={t('caregiver.testHint')}>
      {training.isError && <HcErrorState onRetry={() => void training.refetch()} />}
      {slots.isError && <HcErrorState onRetry={() => void slots.refetch()} />}
      <CaregiverPanel title={t('caregiver.interviewSlotsTitle')}>
        {slots.isPending ? (
          <HcLoading lines={2} />
        ) : slots.data?.length === 0 ? (
          <p className="m-0 text-hc-body text-hc-text-secondary">{t('caregiver.interviewSlotsEmpty')}</p>
        ) : (
          slots.data?.map((slot) => (
            <div
              key={slot.id}
              className="flex flex-wrap items-center justify-between gap-hc-sm border-b border-hc-border py-hc-sm"
            >
              <span className="text-hc-body text-hc-text-primary">{new Date(slot.startsAt).toLocaleString()}</span>
              <HcPrimaryButton disabled={bookInterview.isPending} onClick={() => bookInterview.mutate(slot.id)}>
                {t('caregiver.interviewBook')}
              </HcPrimaryButton>
            </div>
          ))
        )}
        {bookInterview.isError && (
          <p role="alert" className="m-0 text-hc-body text-hc-danger">
            {t('caregiver.interviewBookError')}
          </p>
        )}
      </CaregiverPanel>
      {training.data?.map((course) => (
        <CaregiverPanel key={`${course.courseCode}-${course.version}`} title={course.title}>
          <p className="m-0 text-hc-caption text-hc-text-secondary">
            {t('caregiver.trainingVersion', { version: course.version })}
          </p>
          {course.lessons.map((lesson) => (
            <section key={lesson.id} className="flex flex-col gap-hc-sm border-b border-hc-border py-hc-md">
              <h3 className="m-0 text-hc-subtitle text-hc-text-primary">{lesson.title}</h3>
              {lesson.contentType === 'VIDEO' ? (
                <a href={lesson.content} target="_blank" rel="noreferrer" className="text-hc-body text-hc-primary">
                  {t('caregiver.trainingWatchVideo')}
                </a>
              ) : (
                <p className="m-0 whitespace-pre-wrap text-hc-body text-hc-text-secondary">{lesson.content}</p>
              )}
              {lesson.completed ? (
                <p className="m-0 text-hc-caption text-hc-success">{t('caregiver.trainingLessonDone')}</p>
              ) : (
                <>
                  {lesson.questions.map((question, index) => (
                    <fieldset key={question.id} className="flex flex-col gap-hc-sm border-0 p-0">
                      <legend className="font-semibold text-hc-text-primary">
                        {index + 1}. {question.prompt}
                      </legend>
                      {question.options.map((option) => (
                        <HcRadioOption
                          key={option.id}
                          name={`${course.courseCode}-${lesson.id}-${question.id}`}
                          value={option.id}
                          checked={trainingAnswers[`${course.courseCode}:${lesson.id}:${question.id}`] === option.id}
                          onChange={(value) =>
                            setTrainingAnswers((current) => ({
                              ...current,
                              [`${course.courseCode}:${lesson.id}:${question.id}`]: value,
                            }))
                          }
                          title={option.label}
                        />
                      ))}
                    </fieldset>
                  ))}
                  <HcPrimaryButton
                    loading={completeLesson.isPending}
                    disabled={lesson.questions.some(
                      (question) => !trainingAnswers[`${course.courseCode}:${lesson.id}:${question.id}`],
                    )}
                    onClick={() =>
                      completeLesson.mutate({
                        courseCode: course.courseCode,
                        lessonId: lesson.id,
                        lessonAnswers: Object.fromEntries(
                          lesson.questions.flatMap((question) => {
                            const answer = trainingAnswers[`${course.courseCode}:${lesson.id}:${question.id}`];
                            return answer ? [[question.id, answer]] : [];
                          }),
                        ),
                      })
                    }
                  >
                    {t('caregiver.trainingCompleteLesson')}
                  </HcPrimaryButton>
                </>
              )}
            </section>
          ))}
          {course.completed && (
            <p className="m-0 text-hc-body font-semibold text-hc-success">{t('caregiver.trainingCourseDone')}</p>
          )}
        </CaregiverPanel>
      ))}
      {!training.isPending && training.data?.length === 0 && (
        <CaregiverPanel title={t('caregiver.trainingTitle')}>
          <p className="m-0 text-hc-body text-hc-text-secondary">{t('caregiver.trainingNoCourses')}</p>
        </CaregiverPanel>
      )}
      {result && (
        <CaregiverPanel title={result.passed ? t('caregiver.testPassed') : t('caregiver.testFailed')}>
          <p className="m-0 text-hc-body text-hc-text-primary">
            {t('caregiver.testScore', { score: Math.round(result.score) })}
          </p>
          <div className="flex flex-wrap gap-hc-xs">
            {result.badges.map((code) => (
              <HcStatusBadge
                key={code}
                label={t('caregiver.testVerifiedSkill', { skill: testLabel(code) })}
                tone="success"
              />
            ))}
          </div>
          {result.retryAfter && (
            <p className="m-0 text-hc-body text-hc-text-secondary">
              {t('caregiver.testRetryAfter', { date: new Date(result.retryAfter).toLocaleDateString() })}
            </p>
          )}
        </CaregiverPanel>
      )}
      {!session ? (
        <CaregiverPanel title={t('caregiver.testAvailable')}>
          {list.data.length === 0 ? (
            <p className="m-0 text-hc-body text-hc-text-secondary">{t('caregiver.testNoTests')}</p>
          ) : (
            list.data.map((test) => (
              <div
                key={`${test.testCode}-${test.version}`}
                className="flex flex-wrap items-center justify-between gap-hc-md border-b border-hc-border py-hc-sm"
              >
                <div>
                  <p className="m-0 font-semibold text-hc-text-primary">{testLabel(test.testCode)}</p>
                  <p className="m-0 text-hc-caption text-hc-text-secondary">
                    {t('caregiver.testMeta', {
                      count: test.questionCount,
                      minutes: test.timeLimitMinutes,
                      score: test.passingScore,
                    })}
                  </p>
                </div>
                <HcPrimaryButton disabled={start.isPending} onClick={() => start.mutate(test.testCode)}>
                  {t('caregiver.testStart')}
                </HcPrimaryButton>
              </div>
            ))
          )}
          {start.isError && (
            <p role="alert" className="m-0 text-hc-body text-hc-danger">
              {t('caregiver.testStartError')}
            </p>
          )}
        </CaregiverPanel>
      ) : (
        <CaregiverPanel title={t('caregiver.testInProgress')}>
          <p className="m-0 text-hc-caption text-hc-text-secondary">
            {t('caregiver.testDeadline', { date: new Date(session.expiresAt).toLocaleTimeString() })}
          </p>
          {session.questions.map((question, index) => (
            <fieldset
              key={question.id}
              className="flex flex-col gap-hc-sm border-0 border-b border-hc-border p-0 py-hc-md"
            >
              <legend className="font-semibold text-hc-text-primary">
                {index + 1}. {question.prompt}
              </legend>
              {question.options.map((option) => (
                <HcRadioOption
                  key={option.id}
                  name={question.id}
                  value={option.id}
                  checked={answers[question.id] === option.id}
                  onChange={(value) => setAnswers((current) => ({ ...current, [question.id]: value }))}
                  title={option.label}
                />
              ))}
            </fieldset>
          ))}
          {submit.isError && (
            <p role="alert" className="m-0 text-hc-body text-hc-danger">
              {t('caregiver.testSubmitError')}
            </p>
          )}
          <HcPrimaryButton
            disabled={submit.isPending || Object.keys(answers).length !== session.questions.length}
            onClick={() => submit.mutate()}
          >
            {t('caregiver.testSubmit')}
          </HcPrimaryButton>
        </CaregiverPanel>
      )}
    </CaregiverPageFrame>
  );
}
